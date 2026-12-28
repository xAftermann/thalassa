# Changelog

Thalassa, woldan wno91x xafterman xaeonn. Copyright 2026. All rights reserved.

A section goes to GitHub, Modrinth and CurseForge as it stands here. English first, Turkish below.

## 0.2.0

Now for Fabric, Quilt, Forge and NeoForge, from Minecraft 1.20 to 26.4.1. Take the file with your loader and version in its name, Quilt takes the Fabric file.

- Up to 26.2 a new chunk takes about a third of the time, as before. On 26.3 and newer the game does most of this work by itself: there it is only about a quarter less time, and the processor works clearly more for it
- The same seed still gives the same world. 83 million blocks were compared on 48 pairs of version and loader, there was no difference
- Fixed: on Quilt 0.1.0 did not load all of its parts, please update there
- C2ME is found by its own files now
- Not tried yet: other mods on Forge and NeoForge, a dedicated server, other seeds in the block comparison, and games that run for many hours. Please keep a backup of worlds you care about

**Türkçe**

Artık Fabric, Quilt, Forge ve NeoForge için, Minecraft 1.20'den 26.4.1'e kadar. Adında kendi yükleyicin ve sürümün yazan dosyayı al, Quilt Fabric dosyasını kullanır.

- 26.2'ye kadar yeni bir chunk eskisi gibi sürenin yaklaşık üçte birini alır. 26.3 ve sonrasında oyun bu işin çoğunu kendisi yapar: orada süre yalnızca yaklaşık dörtte bir kısalır ve işlemci bunun için belirgin biçimde fazla çalışır
- Aynı seed yine aynı dünyayı verir. 48 sürüm ve yükleyici çiftinde 83'er milyon blok karşılaştırıldı, fark çıkmadı
- Düzeltildi: 0.1.0 Quilt'te bütün parçalarını yüklemiyordu, orada lütfen güncelle
- C2ME artık kendi dosyalarından tanınır
- Henüz denenmedi: Forge ve NeoForge'da başka modlar, ayrı sunucu, blok karşılaştırmasında başka seed'ler ve saatler süren oyun. Değer verdiğin dünyaların yedeğini al

## 0.1.0

First release, for Minecraft 1.21.1 on Fabric. A backup of worlds you care about is a good idea, as with every new mod that works on worlds.

- New chunks take about a third of the time they took before, measured on the same land: 6.4 ms instead of 19.9 ms on a Ryzen 7 7700
- The same seed still gives the same world. 165 million blocks in three dimensions were compared with the game without the mod, there was no difference
- Surface, caves, building plans, trees and ores of many chunks are worked on at the same time. Chunks that touch each other keep the order the game gave them
- The land itself is worked out with less effort: noise, biomes, buildings in the ground, water and lava
- Nine switches in `config/thalassa.json`, one for every part
- Next to C2ME the parts that do the same work or do not get along with it stay off by themselves
- Not tried yet: a dedicated server, other seeds in the block comparison, and games that run for many hours

**Türkçe**

İlk sürüm, Fabric üzerinde Minecraft 1.21.1 için. Dünyalarla çalışan her yeni modda olduğu gibi, değer verdiğin dünyaların yedeğini almak iyi olur.

- Yeni chunklar eskisinin yaklaşık üçte biri kadar sürer, aynı arazide ölçüldü: Ryzen 7 7700'de 19,9 ms yerine 6,4 ms
- Aynı seed yine aynı dünyayı verir. Üç boyutta 165 milyon blok modsuz oyunla karşılaştırıldı, fark çıkmadı
- Birçok chunk'ın yüzeyi, mağaraları, yapı planları, ağaçları ve madenleri aynı anda işlenir. Birbirine değen chunklar oyunun verdiği sırayı korur
- Arazinin kendisi daha az işle hesaplanır: gürültü, biyomlar, zemindeki yapılar, su ve lav
- `config/thalassa.json` içinde dokuz anahtar, her parça için bir tane
- C2ME varken aynı işi yapan ya da onunla anlaşamayan parçalar kendiliğinden kapalı kalır
- Henüz denenmedi: ayrı sunucu, blok karşılaştırmasında başka seed'ler ve saatler süren oyun
