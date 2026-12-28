# Thalassa
# woldan wno91x xafterman xaeonn
# Copyright 2026. All rights reserved.
#
# Runs a program on a Windows desktop of its own that nobody sees. Its windows cannot come to the front and never get the
# mouse or the keyboard of the person at this computer. Everything it starts belongs to one job, so all of it ends together,
# also when this script itself is stopped from outside.
import ctypes
import msvcrt
import os
import subprocess
import time
from ctypes import wintypes as w

user = ctypes.WinDLL("user32", use_last_error=True)
kernel = ctypes.WinDLL("kernel32", use_last_error=True)
NAME = "ThalassaTest"
NEW = 0x4000 | 0x08000000 | 0x400 | 0x4      # below normal priority, no console, unicode environment, suspended
EACH = ctypes.WINFUNCTYPE(w.BOOL, w.HWND, w.LPARAM)


class Startup(ctypes.Structure):
    _fields_ = [("cb", w.DWORD), ("reserved", w.LPWSTR), ("desktop", w.LPWSTR), ("title", w.LPWSTR),
                *[(n, w.DWORD) for n in ("x", "y", "xsize", "ysize", "xchars", "ychars", "fill", "flags")],
                ("show", w.WORD), ("cbreserved", w.WORD), ("reserved2", ctypes.c_void_p), ("stdin", w.HANDLE), ("stdout", w.HANDLE), ("stderr", w.HANDLE)]


class Made(ctypes.Structure):
    _fields_ = [("process", w.HANDLE), ("thread", w.HANDLE), ("pid", w.DWORD), ("tid", w.DWORD)]


class Limits(ctypes.Structure):
    _fields_ = [("processtime", ctypes.c_int64), ("jobtime", ctypes.c_int64), ("flags", w.DWORD), ("least", ctypes.c_size_t), ("most", ctypes.c_size_t),
                ("active", w.DWORD), ("affinity", ctypes.c_size_t), ("priority", w.DWORD), ("scheduling", w.DWORD), ("io", ctypes.c_uint64 * 6),
                *[(n, ctypes.c_size_t) for n in ("processmemory", "jobmemory", "processpeak", "jobpeak")]]


def declare(library, name, result, *arguments):
    function = getattr(library, name)
    function.restype, function.argtypes = result, arguments


declare(user, "CreateDesktopW", w.HANDLE, w.LPCWSTR, w.LPCWSTR, ctypes.c_void_p, w.DWORD, w.DWORD, ctypes.c_void_p)
declare(user, "CloseDesktop", w.BOOL, w.HANDLE)
declare(user, "EnumWindows", w.BOOL, EACH, w.LPARAM)
declare(user, "IsWindowVisible", w.BOOL, w.HWND)
declare(user, "GetClassNameW", ctypes.c_int, w.HWND, w.LPWSTR, ctypes.c_int)
declare(user, "GetWindowThreadProcessId", w.DWORD, w.HWND, ctypes.POINTER(w.DWORD))
declare(user, "GetClipCursor", w.BOOL, ctypes.POINTER(w.RECT))
declare(kernel, "OpenProcess", w.HANDLE, w.DWORD, w.BOOL, w.DWORD)
declare(kernel, "QueryFullProcessImageNameW", w.BOOL, w.HANDLE, w.DWORD, w.LPWSTR, ctypes.POINTER(w.DWORD))
declare(kernel, "CreateProcessW", w.BOOL, w.LPCWSTR, w.LPWSTR, ctypes.c_void_p, ctypes.c_void_p, w.BOOL, w.DWORD, ctypes.c_void_p, w.LPCWSTR,
        ctypes.POINTER(Startup), ctypes.POINTER(Made))
declare(kernel, "CreateJobObjectW", w.HANDLE, ctypes.c_void_p, w.LPCWSTR)
declare(kernel, "SetInformationJobObject", w.BOOL, w.HANDLE, ctypes.c_int, ctypes.c_void_p, w.DWORD)
declare(kernel, "AssignProcessToJobObject", w.BOOL, w.HANDLE, w.HANDLE)
declare(kernel, "TerminateJobObject", w.BOOL, w.HANDLE, w.UINT)
declare(kernel, "ResumeThread", w.DWORD, w.HANDLE)
declare(kernel, "WaitForSingleObject", w.DWORD, w.HANDLE, w.DWORD)
declare(kernel, "TerminateProcess", w.BOOL, w.HANDLE, w.UINT)
declare(kernel, "GetExitCodeProcess", w.BOOL, w.HANDLE, ctypes.POINTER(w.DWORD))
declare(kernel, "CloseHandle", w.BOOL, w.HANDLE)


def program(pid):
    process = kernel.OpenProcess(0x1000, False, pid)
    if not process:
        return ""
    name, size = ctypes.create_unicode_buffer(1024), w.DWORD(1024)
    kernel.QueryFullProcessImageNameW(process, 0, name, ctypes.byref(size))
    kernel.CloseHandle(process)
    return name.value.lower()


def windows():
    """Process id, program and window class of everything visible on the screen of the user. The hidden desktop is not part of it."""
    found = set()

    def look(window, _):
        if user.IsWindowVisible(window):
            pid, kind = w.DWORD(), ctypes.create_unicode_buffer(256)
            user.GetWindowThreadProcessId(window, ctypes.byref(pid))
            user.GetClassNameW(window, kind, 256)
            found.add((pid.value, kind.value))
        return True

    user.EnumWindows(EACH(look), 0)
    return [(pid, program(pid), kind) for pid, kind in found]


HELD = 2


def caught():
    """True while some program holds the mouse in a part of the screen, like a game does."""
    area = w.RECT()
    user.GetClipCursor(ctypes.byref(area))
    return area.right - area.left < user.GetSystemMetrics(78) * 0.98 or area.bottom - area.top < user.GetSystemMetrics(79) * 0.98


def failed(what):
    raise SystemExit(f"{what}: {ctypes.WinError(ctypes.get_last_error())}")


def run(command, folder, environment, log, seconds, playing, stuck=lambda: None):
    """Runs the command until it ends. Gives None, or the reason why it was ended early. A reason from stuck() ends it too."""
    desktop = user.CreateDesktopW(NAME, None, None, 0, 0x10000000, None)
    if not desktop:
        # INVARIANT: without the hidden desktop nothing starts at all.
        failed("No hidden desktop")
    job = kernel.CreateJobObjectW(None, None)
    limits = Limits(flags=0x2000)
    if not job or not kernel.SetInformationJobObject(job, 9, ctypes.byref(limits), ctypes.sizeof(limits)):
        failed("No job")
    try:
        with open(log, "wb") as out, open(os.devnull, "rb") as void:
            start, made = Startup(), Made()
            start.cb, start.desktop, start.flags = ctypes.sizeof(Startup), NAME, 0x100
            handles = [msvcrt.get_osfhandle(f.fileno()) for f in (void, out)]
            for handle in handles:
                os.set_handle_inheritable(handle, True)
            start.stdin, start.stdout, start.stderr = handles[0], handles[1], handles[1]
            block = ctypes.create_unicode_buffer("".join(f"{k}={v}\0" for k, v in sorted(environment.items(), key=lambda e: e[0].upper())) + "\0")
            line = ctypes.create_unicode_buffer(subprocess.list2cmdline(command))
            if not kernel.CreateProcessW(None, line, None, None, True, NEW, block, str(folder), ctypes.byref(start), ctypes.byref(made)):
                failed("Not started")
            if not kernel.AssignProcessToJobObject(job, made.process):
                kernel.TerminateProcess(made.process, 1)
                failed("Not in the job")
            kernel.ResumeThread(made.thread)
            try:
                last, look, free = time.time() + seconds, 0, time.time()
                while kernel.WaitForSingleObject(made.process, 200):
                    if time.time() > last:
                        return "out of time"
                    # A dragged window or a screenshot holds the mouse for a moment, a game keeps it
                    if not caught():
                        free = time.time()
                    elif time.time() - free > HELD:
                        return "another program took the mouse, this client made room for it"
                    if time.time() > look:
                        look = time.time() + 1.5
                        if playing():
                            return "the player opened a game, this client made room for it"
                        if stuck():
                            return stuck()
                code = w.DWORD()
                kernel.GetExitCodeProcess(made.process, ctypes.byref(code))
                return f"it ended by itself with {code.value:#x}" if code.value else None
            finally:
                kernel.TerminateJobObject(job, 1)
                kernel.WaitForSingleObject(made.process, 8000)
                kernel.CloseHandle(made.thread)
                kernel.CloseHandle(made.process)
    finally:
        kernel.CloseHandle(job)
        user.CloseDesktop(desktop)
