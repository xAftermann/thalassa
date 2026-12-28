# Changelog

Thalassa, woldan wno91x xafterman xaeonn. Copyright 2026. All rights reserved.

A section goes to GitHub, Modrinth and CurseForge as it stands here. English first, Turkish below.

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
