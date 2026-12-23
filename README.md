# StarNav: Celestial Navigation

Мод для Minecraft 1.21.1 (NeoForge): навигация по небу с секстантом, астролябией,
хронометром, солнечными часами, морским компасом и картой, которую рисуют от руки.

Нужен [Create](https://modrinth.com/mod/create) 6. Patchouli (книга-гайд) по желанию.

## Сборка

Нужна Java 21.

```
./gradlew build
```

Готовый jar лежит в `build/libs/`.

## Запуск для разработки

```
./gradlew runClient
./gradlew runServer
```

Код лежит в `java/`, ресурсы в `resources/`. Версия мода задаётся в
`resources/META-INF/neoforge.mods.toml`, версии Minecraft-библиотек в `gradle.properties`.
