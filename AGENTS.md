# Repository Guidelines

## Project Structure & Module Organization
- Android app module in `app/`. Source under `app/src/main/java/com/mcallzbl/screenshotsorter/` with `base/`, `di/`, and `ui/theme/` packages. Resources in `app/src/main/res/`.
- Unit tests: `app/src/test/java/…`; Instrumented/UI tests: `app/src/androidTest/java/…`.
- Build configuration uses Gradle Kotlin DSL and version catalogs (`gradle/libs.versions.toml`). Update dependencies there.

## Build, Test, and Development Commands
- Build debug APK: `./gradlew assembleDebug` (outputs named like `com.mcallzbl.screenshotsorter_debug_v1.0_YYYY.MM.DD.apk`).
- Install on device/emulator: `./gradlew installDebug`.
- Run unit tests: `./gradlew testDebugUnitTest`.
- Run instrumented/Compose UI tests (device/emulator required): `./gradlew connectedAndroidTest`.
- Android Lint: `./gradlew lint`.
- Release build: `./gradlew :app:assembleRelease`.

## Coding Style & Naming Conventions
- Kotlin style: `kotlin.code.style=official` (see `gradle.properties`). Use 4‑space indent, braces on same line.
- Names: Classes/Objects `PascalCase`; methods/vars `camelCase`; constants `UPPER_SNAKE_CASE`; packages lowercase.
- Keep DI providers in `di/` (Hilt). Base classes go in `base/`. UI components/themes in `ui/`.
- Prefer Jetpack Compose and Material 3 as in existing code. Avoid adding libraries without discussing impact; manage versions via `libs.versions.toml`.

## Testing Guidelines
- Unit tests with JUnit in `app/src/test`. Name tests `<ClassName>Test`.
- Instrumented/Compose UI tests in `app/src/androidTest`. Name tests `<Feature>InstrumentedTest` and use `androidx.compose.ui.test` APIs.
- Test public logic and critical flows. Mock I/O and use coroutines test utilities where applicable.

## Commit & Pull Request Guidelines
- History is minimal; no strict convention enforced. Use imperative, descriptive subject lines. Conventional Commits are encouraged: `feat:`, `fix:`, `refactor:`, `test:`, `chore:`.
- PRs should include: concise description, screenshots for UI changes, reproduction/validation steps, and linked issues. Ensure `assembleDebug`, unit tests, and lint pass locally.

## Security & Configuration Tips
- Do not commit secrets or API keys. Move environment‑specific values (e.g., base URL) to Gradle config (e.g., `BuildConfig` field) or `local.properties`, and read them at runtime.
- Minimum SDK 26; target/compile SDK 36; JVM target 11. Verify new APIs match minSdk or gate with runtime checks.

## Agent‑Specific Instructions
- When modifying code, keep changes focused and follow the package layout. Update docs and tests alongside code. If you add dependencies, edit `gradle/libs.versions.toml` and `app/build.gradle.kts` consistently.

## 截图整理器需求与实现要点
- 启动权限：首次启动请求“管理所有文件”权限（Android 11+ 使用 `ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION`）；未授权时停止整理并引导到系统设置。
- 目录选择与记忆：使用 SAF 目录选择器（`ACTION_OPEN_DOCUMENT_TREE`）让用户选择截图目录；使用 DataStore 持久化所选目录，允许随时切换。
- 处理范围：仅在所选根目录内处理 `.png`/`.jpg` 文件；忽略其他类型与非图片文件，避免误伤。
- 归档规则：按“修改时间”归档至 `YYYY/MM/DD/` 三级目录；示例：`…/Screenshots/2025/12/15/IMG_1234.jpg`。
- 时间与原子性：移动需保持 `mtime` 不变；同分区优先原子移动（`ATOMIC_MOVE`）；跨分区复制后恢复时间戳再删除源，确保幂等。
- 进度与中断：显示总进度与当前文件；支持取消；重启后跳过已在目标位置的文件，实现续传且无需额外状态即可恢复。
- 安全性：仅在选择的目录内操作；不删除非目标类型文件；空间不足时停止并提示。
- README 更新：实现完成后在 `README.md` 增补权限申请、目录选择、整理策略、取消与续传说明、限制与常见问题。
