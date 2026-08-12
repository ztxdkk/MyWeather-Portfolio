# MyWeather

一个用于查询城市实时天气的 Android 学习项目。输入中文或英文城市名后，应用通过和风天气城市搜索与实时天气接口展示温度、体感温度、天气状况和风力。

## 界面

<p>
  <img src="docs/screenshots/weather-portrait.png" width="280" alt="MyWeather 竖屏初始界面">
  <img src="docs/screenshots/weather-validation.png" width="280" alt="MyWeather 空输入校验界面">
</p>

横屏适配效果见 [weather-landscape.png](docs/screenshots/weather-landscape.png)。截图来自 Android模拟器，未使用真实 API Key。

## 技术与架构

- Kotlin、XML、View Binding
- AndroidX ViewModel、LiveData、Kotlin Coroutines
- Retrofit、OkHttp、Gson
- JUnit、Coroutines Test、Espresso

```mermaid
flowchart LR
    A[MainActivity] --> B[WeatherViewModel]
    B --> C[WeatherRepository]
    C --> D[Geo API]
    C --> E[Weather API]
```

`MainActivity` 只收集输入并渲染 `WeatherUiState`。`WeatherViewModel` 负责输入校验和 `Idle / Loading / Success / Empty / Error` 状态转换。`WeatherRepository` 串联城市搜索与天气查询，处理业务码、网络错误和有上限的指数退避重试。

## API Key 配置

1. 在[和风天气开发服务](https://dev.qweather.com/)申请个人 API Key。
2. 在项目设置中复制专属 API Host（格式类似 `abcxyz.qweatherapi.com`；也接受完整 HTTPS 地址）。
3. 将 `local.properties.example` 复制为项目根目录的 `local.properties`。
4. 保留本机 Android SDK 路径，并填写自己的 Host 与 Key：

```properties
sdk.dir=/path/to/Android/Sdk
QWEATHER_API_KEY=your_qweather_api_key
QWEATHER_API_HOST=your-project-id.qweatherapi.com
```

`local.properties` 已被 Git 忽略。Host 或 Key 未配置时项目仍可编译，应用查询时会显示明确的配置提示。为兼容旧本地配置，构建仍接受 `WEATHER_API_KEY`，新配置统一使用 `QWEATHER_API_KEY`。API Key 通过 `X-QW-Api-Key` 请求头发送；Debug 网络日志仅使用 BASIC 级别并显式脱敏该请求头，Release 不注册日志拦截器。

> Android 客户端中的 Key 最终仍可能被逆向提取。生产应用应由服务端代理第三方请求并在服务端保存凭据；这里的本地配置方案只适用于学习项目。

## 构建与验证

环境要求：Android Studio 或 JDK 17+、Android SDK 36。仓库包含 Gradle Wrapper，无需单独安装 Gradle。

Windows PowerShell：

```powershell
.\gradlew.bat lintDebug testDebugUnitTest assembleDebug
```

macOS / Linux：

```bash
./gradlew lintDebug testDebugUnitTest assembleDebug
```

连接模拟器或设备后运行界面冒烟测试：

```bash
./gradlew connectedDebugAndroidTest
```

当前测试覆盖：

- 空值、中文、英文、空格归一化与非法字符输入
- 城市搜索和天气查询成功、空结果、缺失配置
- IO 错误重试、指数退避序列、不可重试 HTTP 错误
- ViewModel 的 Loading 到 Success / Error 状态顺序
- API Key 使用请求头传输，Debug Logger 配置请求头脱敏
- 设备端空输入点击与错误展示

GitHub Actions 会在空 Key 环境先通过独立的官方 Action 校验 Gradle Wrapper，再执行 `lintDebug`、`testDebugUnitTest` 和 `assembleDebug`。

## 错误处理

Repository 将错误区分为配置缺失、城市未找到、空天气数据、网络异常、HTTP 错误、接口业务错误和未知错误。仅 IO、HTTP 429 与 5xx 会重试，最多 3 次，等待时间为 400ms、800ms；其他错误立即返回。

## 已知限制

- 数据依赖第三方接口可用性和调用额度。
- 当前只展示实时天气，不包含预报、定位、缓存或离线数据。
- 城市重名时使用接口返回的第一项，没有地区选择界面。
