package com.example.myweather.domain

sealed class WeatherFailure(message: String, cause: Throwable? = null) : Exception(message, cause) {
    class Configuration : WeatherFailure(
        "请先在 local.properties 中配置 QWEATHER_API_HOST 和 QWEATHER_API_KEY"
    )
    class NotFound : WeatherFailure("未找到该城市，请检查输入")
    class Network(cause: Throwable) : WeatherFailure("网络连接失败，请稍后重试", cause)
    class Http(val statusCode: Int, cause: Throwable) :
        WeatherFailure("服务请求失败（HTTP $statusCode）", cause)
    class Service(code: String) : WeatherFailure("天气服务返回错误（代码 $code）")
    class Empty : WeatherFailure("天气数据为空")
    class Unexpected(cause: Throwable) : WeatherFailure("发生未知错误，请稍后重试", cause)
}
