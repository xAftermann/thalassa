# Mağaza sayfası

Thalassa, woldan wno91x xafterman xaeonn. Copyright 2026. All rights reserved.

Modrinth ve CurseForge için tek metin. Önce burada değiştir, sonra kopyala. Sürüm notları `CHANGELOG.md` içinden gelir.

| Alan | Değer |
|---|---|
| Ad | Thalassa, CurseForge'da Neptune Thalassa (Thalassa adı orada dolu) |
| Özet | Makes new chunks and new worlds faster. The same seed still gives the same world. |
| Lisans | All Rights Reserved |
| Ortam | Dünyayı üreten taraf: tek oyunculu ya da sunucu, sunucuya bağlanan istemcide gerekmez |
| Loader ve Minecraft | yalnızca denenenler: Fabric 1.21.1 |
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

### Is the world really the same?

165 million blocks in the Overworld, the Nether and the End were compared with the game without the mod: blocks, biomes, heights, light, chests and buildings. There was no difference. This was done with one seed.

### Next to other mods

- **Sodium, Iris, Lithium:** tried together, the world stays the same
- **C2ME:** the parts that do the same work or do not get along with it stay off by themselves
- **Not tried yet:** a dedicated server, other mods that change how land is made, and games that run for many hours. Please keep a backup of worlds you care about

### Install

Put the file into `.minecraft/mods`, nothing else is needed, Fabric API is not required. It works where the world is made: in singleplayer and for the one who hosts. On a server of somebody else it changes nothing.

Every part has its switch in `config/thalassa.json`. A change needs a restart of the game.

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

### Dünya gerçekten aynı mı?

Dünya, Nether ve End'de 165 milyon blok modsuz oyunla karşılaştırıldı: bloklar, biyomlar, yükseklikler, ışık, sandıklar ve yapılar. Fark çıkmadı. Bu tek bir seed ile yapıldı.

### Başka modlarla

- **Sodium, Iris, Lithium:** birlikte denendi, dünya aynı kalır
- **C2ME:** aynı işi yapan ya da onunla anlaşamayan parçalar kendiliğinden kapalı kalır
- **Henüz denenmedi:** ayrı sunucu, arazinin yapılışını değiştiren başka modlar ve saatler süren oyun. Değer verdiğin dünyaların yedeğini al

### Kurulum

Dosyayı `.minecraft/mods` klasörüne koy, başka bir şey gerekmez, Fabric API şart değil. Dünya nerede üretiliyorsa orada çalışır: tek oyunculuda ve dünyayı açan kişide. Başkasının sunucusunda bir şey değiştirmez.

Her parçanın anahtarı `config/thalassa.json` içindedir. Değişiklik için oyunu yeniden başlat.

Soru, hata ve öneriler: https://discord.gg/6dAdB9UCun
