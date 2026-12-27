package io.github.lycoreco_neneko.monotone

import android.content.Intent
import android.os.Bundle
import io.github.lycoreco_neneko.monotone.databinding.ActivityAboutBinding
import io.github.lycoreco_neneko.monotone.ui.BaseActivity
import io.github.lycoreco_neneko.monotone.ui.configure
import io.github.lycoreco_neneko.monotone.util.ExternalLinks

class AboutActivity : BaseActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val binding = ActivityAboutBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.header.configure(this, getString(R.string.about_title))
        binding.aboutVersion.text = getString(
            R.string.about_version,
            BuildConfig.VERSION_NAME,
            BuildConfig.VERSION_CODE,
        )
        binding.sourceButton.setOnClickListener {
            ExternalLinks.open(this, getString(R.string.project_url))
        }
        binding.licensesButton.setOnClickListener {
            startActivity(Intent(this, LicensesActivity::class.java))
        }
    }
}
