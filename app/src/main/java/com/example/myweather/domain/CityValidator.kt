package com.example.myweather.domain

object CityValidator {
    private val supportedCharacters = Regex("^[\\p{L}]+(?:[ '-][\\p{L}]+)*$")

    fun validate(input: String): CityValidation {
        val normalized = input.trim().replace(Regex("\\s+"), " ")
        return when {
            normalized.isEmpty() -> CityValidation.Invalid("请输入城市名")
            normalized.length > 50 -> CityValidation.Invalid("城市名不能超过50个字符")
            !supportedCharacters.matches(normalized) ->
                CityValidation.Invalid("城市名包含不支持的字符")
            else -> CityValidation.Valid(normalized)
        }
    }
}

sealed interface CityValidation {
    data class Valid(val city: String) : CityValidation
    data class Invalid(val message: String) : CityValidation
}
