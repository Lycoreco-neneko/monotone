package io.github.lycoreco_neneko.monotone.util

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import io.github.lycoreco_neneko.monotone.R

object ExternalLinks {
    fun open(activity: Activity, url: String) {
        try {
            activity.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(activity, R.string.browser_unavailable, Toast.LENGTH_SHORT).show()
        }
    }
}
