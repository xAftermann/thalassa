# Mağaza sayfası

Thalassa, woldan wno91x xafterman xaeonn. Copyright 2026. All rights reserved.

Modrinth ve CurseForge için tek metin. Önce burada değiştir, sonra kopyala. Sürüm notları `CHANGELOG.md` içinden gelir.

| Alan | Değer |
|---|---|
| Ad | Thalassa, CurseForge'da Neptune Thalassa (Thalassa adı orada dolu) |
| Özet | Makes new chunks and new worlds faster. The same seed still gives the same world. |
| Lisans | All Rights Reserved |
| Ortam | Dünyayı üreten taraf: tek oyunculu ya da sunucu, sunucuya bağlanan istemcide gerekmez |
| Loader ve Minecraft | Fabric, Quilt, Forge, NeoForge, 1.20 ile 26.4.1 arası, her dosyada adındaki aralık. 0.1.0 yalnızca Fabric 1.21.1 |
| Kategoriler | Modrinth: Optimization, World Generation. CurseForge: Performance, World Gen |
| Discord | https://discord.gg/6dAdB9UCun |
| Kaynak | https://github.com/xAftermann/thalassa |

Yazılan her sayı ölçülmüş olmalı. Sunucu ve başka sürümler denenmeden yazılmaz.

## Description (English)

**Thalassa** makes new chunks and new worlds faster. The same seed still gives the same world, block for block.

### What it does

- **Many chunks at once:** surface, caves, building plans, trees and ores of many chunks are worked on at the same time. Chunks that touch each other keep the order the game gave them, so the world stays the same
- **Less work for the land:** noise, biomes, buildings in the ground, water and lava are worked out in a shorter way with the same result

### Measured

Fabric 1.21.1, Ryzen 7 7700 with 16 threads, 4 GB of memory for the game.

| | Without | With Thalassa |
|---|---|---|
| Time for one new chunk, same land | 19.9 ms | 6.4 ms |
| New world until 12 chunks of view are there | 12.0 s | 6.1 s |
| New world until you are in it | 2.6 s | 1.8 s |

The last two lines are for the second and later worlds after the game was started. For the first world after a start the runs differed too much for a promise. With fewer processor cores the gain is smaller. Chunks that already exist do not load faster.

### Versions

One file per version, for Fabric, Quilt, Forge and NeoForge. Quilt takes the Fabric file.

| Minecraft | Time for one new chunk | Work for the processor |
|---|---|---|
| 1.20 to 1.20.6 | 65% to 66% less | 23% to 49% more |
| 1.21 to 1.21.10 | 65% to 69% less | 13% to 32% less |
| 1.21.11 to 26.2 | 64% to 66% less | 17% to 30% more |
| 26.3 to 26.4.1 | 23% to 25% less | 53% to 73% more |

Measured on Fabric, once per version, on the same processor. Quilt, Forge and NeoForge were measured on 1.21.1 only, with 66% to 67% less. From 26.3 on the game does most of this work by itself, so the gain there is small and costs the processor clearly more. NeoForge starts at 1.20.2, Forge has no file for 1.20.5 and 1.21.2.

### Is the world really the same?

On Fabric 1.21.1, 165 million blocks in the Overworld, the Nether and the End were compared with the game without the mod: blocks, biomes, heights, light, chests and buildings. On 15 versions of Fabric and of Forge, 14 of NeoForge and 4 of Quilt it was 83 million blocks each. There was no difference. This was done with one seed. On Forge and NeoForge the kind of monster in dungeon spawners is left out, NeoForge changes it by itself after every start. A few versions in between were checked without starting the game: 1.20, 1.20.3, 1.20.5, 1.21, 1.21.2, 1.21.6, 1.21.7, 1.21.9, 26.1, 26.1.1 and 26.4.

### Next to other mods

- **Sodium, Iris, Lithium:** tried together on Fabric, the world stays the same
- **C2ME:** the parts that do the same work or do not get along with it stay off by themselves, tried on Fabric
- **Not tried yet:** other mods on Forge and NeoForge, a dedicated server, other mods that change how land is made, and games that run for many hours. Please keep a backup of worlds you care about

### Install

Put the file into `.minecraft/mods`, nothing else is needed, Fabric API is not required. It works where the world is made: in singleplayer and for the one who hosts. On a server of somebody else it changes nothing.

Every part your version has comes with a switch in `config/thalassa.json`. A change needs a restart of the game.

Questions, bugs and ideas: https://discord.gg/6dAdB9UCun

---

## Türkçe

**Thalassa** yeni chunkları ve yeni dünyaları hızlandırır. Aynı seed yine blok blok aynı dünyayı verir.

### Ne yapar

- **Aynı anda birçok chunk:** birçok chunk'ın yüzeyi, mağaraları, yapı planları, ağaçları ve madenleri aynı anda işlenir. Birbirine değen chunklar oyunun verdiği sırayı korur, bu yüzden dünya aynı kalır
- **Arazi için daha az iş:** gürültü, biyomlar, zemindeki yapılar, su ve lav aynı sonucu veren daha kısa bir yoldan hesaplanır

### Ölçümler

Fabric 1.21.1, 16 iş parçacıklı Ryzen 7 7700, oyuna 4 GB bellek.

| | Modsuz | Thalassa ile |
|---|---|---|
| Bir yeni chunk'ın süresi, aynı arazi | 19,9 ms | 6,4 ms |
| Yeni dünyada 12 chunk görüş dolana kadar | 12,0 sn | 6,1 sn |
| Yeni dünyaya girene kadar | 2,6 sn | 1,8 sn |

Son iki satır, oyun açıldıktan sonraki ikinci ve sonraki dünyalar için. Açılıştan sonraki ilk dünyada ölçümler söz verilemeyecek kadar oynadı. Daha az çekirdekli işlemcide kazanç daha azdır. Var olan chunklar daha hızlı yüklenmez.

### Sürümler

Her sürüm için ayrı dosya var: Fabric, Quilt, Forge ve NeoForge. Quilt, Fabric dosyasını kullanır.

| Minecraft | Bir yeni chunk'ın süresi | İşlemci işi |
|---|---|---|
| 1.20 – 1.20.6 | %65 ile %66 kısa | %23 ile %49 fazla |
| 1.21 – 1.21.10 | %65 ile %69 kısa | %13 ile %32 az |
| 1.21.11 – 26.2 | %64 ile %66 kısa | %17 ile %30 fazla |
| 26.3 – 26.4.1 | %23 ile %25 kısa | %53 ile %73 fazla |

Fabric üzerinde, sürüm başına bir kez, aynı işlemcide ölçüldü. Quilt, Forge ve NeoForge yalnızca 1.21.1'de ölçüldü, orada %66 ile %67 kısa. 26.3'ten sonra oyun bu işin çoğunu kendisi yapar, orada kazanç küçük, işlemciye bedeli belirgin biçimde yüksektir. NeoForge 1.20.2'den başlar, Forge için 1.20.5 ve 1.21.2 dosyası yoktur.

### Dünya gerçekten aynı mı?

Fabric 1.21.1'de Dünya, Nether ve End'de 165 milyon blok modsuz oyunla karşılaştırıldı: bloklar, biyomlar, yükseklikler, ışık, sandıklar ve yapılar. Fabric ve Forge'un 15'er, NeoForge'un 14, Quilt'in 4 sürümünde bu 83'er milyon bloktu. Fark çıkmadı. Bu tek bir seed ile yapıldı. Forge ve NeoForge'da zindan yaratığının türü sayılmaz, NeoForge onu her açılışta kendisi değiştirir. Aradaki birkaç sürüm oyun açılmadan denetlendi: 1.20, 1.20.3, 1.20.5, 1.21, 1.21.2, 1.21.6, 1.21.7, 1.21.9, 26.1, 26.1.1 ve 26.4.

### Başka modlarla

- **Sodium, Iris, Lithium:** Fabric'te birlikte denendi, dünya aynı kalır
- **C2ME:** aynı işi yapan ya da onunla anlaşamayan parçalar kendiliğinden kapalı kalır, Fabric'te denendi
- **Henüz denenmedi:** Forge ve NeoForge'da başka modlar, ayrı sunucu, arazinin yapılışını değiştiren başka modlar ve saatler süren oyun. Değer verdiğin dünyaların yedeğini al

### Kurulum

Dosyayı `.minecraft/mods` klasörüne koy, başka bir şey gerekmez, Fabric API şart değil. Dünya nerede üretiliyorsa orada çalışır: tek oyunculuda ve dünyayı açan kişide. Başkasının sunucusunda bir şey değiştirmez.

Sürümünde bulunan her parçanın anahtarı `config/thalassa.json` içindedir. Değişiklik için oyunu yeniden başlat.

Soru, hata ve öneriler: https://discord.gg/6dAdB9UCun
