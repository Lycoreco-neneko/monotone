package io.github.lycoreco_neneko.monotone.ui

import android.app.Activity
import io.github.lycoreco_neneko.monotone.databinding.ViewPageHeaderBinding

fun ViewPageHeaderBinding.configure(activity: Activity, title: CharSequence) {
    pageTitle.text = title
    backButton.setOnClickListener { activity.finish() }
}
