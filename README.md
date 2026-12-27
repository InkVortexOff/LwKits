# LwKits

[![Paper](https://img.shields.io/badge/Paper-1.21-2f6fb3?style=flat-square)](https://papermc.io/)
![Minecraft](https://img.shields.io/badge/Minecraft-1.21-3fa34d?style=flat-square)
![Java](https://img.shields.io/badge/Java-21-orange?style=flat-square)
![Version](https://img.shields.io/badge/version-1.1.0-blue?style=flat-square)

Киты с точным сохранением слотов, правами и GUI просмотра

[Скачать последний релиз](https://github.com/InkVortexOff/LwKits/releases/latest) · [Все релизы](https://github.com/InkVortexOff/LwKits/releases) · [Сообщить о проблеме](https://github.com/InkVortexOff/LwKits/issues)

## Возможности

- **Киты с точным сохранением слотов, правами и GUI просмотра**
- Команда `/kit` — Управление и получение китов
- Гибкая конфигурация (`config.yml`): разделы `storage`, `settings`, `messages`.
- Необязательные интеграции: LwAntiRelog.

## Команды

| Команда | Описание |
| --- | --- |
| `/kit` | Управление и получение китов · `/kit <название> | create | setinv | setperm | give | gui | list | delete | reload` |

## Права

| Право | Назначение |
| --- | --- |
| `lwkits.use` | Базовый доступ к получению китов |
| `lwkits.gui` | Просмотр китов через /kit gui |
| `lwkits.admin` | Все административные команды LwKits |
| `lwkits.bypass.cooldown` | Игнорировать кулдаун китов |
| `lwkits.kit.*` | Доступ ко всем китам |

## Установка

1. Скачайте `LwKits-1.1.0.jar` со страницы релизов.
2. Положите jar в папку `plugins/` сервера Paper.
3. Запустите сервер — конфигурация появится в `plugins/LwKits/config.yml`.

## Сборка из исходников

```bash
mvn clean package
```

## Автор

Разработано студией **InkVortexOff**.

## Лицензия

MIT — см. файл [LICENSE](LICENSE).
