package io.github.lycoreco_neneko.monotone

import android.os.Bundle
import io.github.lycoreco_neneko.monotone.databinding.ActivityLicensesBinding
import io.github.lycoreco_neneko.monotone.ui.BaseActivity
import io.github.lycoreco_neneko.monotone.ui.configure
import io.github.lycoreco_neneko.monotone.util.ExternalLinks

class LicensesActivity : BaseActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val binding = ActivityLicensesBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.header.configure(this, getString(R.string.licenses_title))
        binding.gplLink.setOnClickListener {
            ExternalLinks.open(this, getString(R.string.license_gpl_url))
        }
        binding.apacheLink.setOnClickListener {
            ExternalLinks.open(this, getString(R.string.license_apache_url))
        }
    }
}
