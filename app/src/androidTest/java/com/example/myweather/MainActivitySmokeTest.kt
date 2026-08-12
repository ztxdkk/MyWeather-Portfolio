package com.example.myweather

import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.matcher.ViewMatchers.hasErrorText
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.ext.junit.rules.ActivityScenarioRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MainActivitySmokeTest {
    @get:Rule
    val activityRule = ActivityScenarioRule(MainActivity::class.java)

    @Test
    fun emptySearchShowsValidationError() {
        onView(withId(R.id.btn_search)).perform(click())
        onView(withId(R.id.et_city_name)).check(
            androidx.test.espresso.assertion.ViewAssertions.matches(hasErrorText("请输入城市名"))
        )
    }
}
