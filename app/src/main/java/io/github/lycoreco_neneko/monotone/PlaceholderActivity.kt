package io.github.lycoreco_neneko.monotone

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import io.github.lycoreco_neneko.monotone.databinding.ActivityPlaceholderBinding
import io.github.lycoreco_neneko.monotone.ui.BaseActivity
import io.github.lycoreco_neneko.monotone.ui.configure

/**
 * 相机、录音、遥控的 v0.1 占位页。不声明或申请任何对应权限。
 */
class PlaceholderActivity : BaseActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val binding = ActivityPlaceholderBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val titleRes = intent.getIntExtra(EXTRA_TITLE, R.string.menu_camera)
        val iconRes = intent.getIntExtra(EXTRA_ICON, R.drawable.ic_menu_camera)
        val detailRes = intent.getIntExtra(EXTRA_DETAIL, R.string.placeholder_camera_detail)

        binding.header.configure(this, getString(R.string.app_name))
        binding.placeholderTitle.setText(titleRes)
        binding.placeholderIcon.setImageResource(iconRes)
        binding.placeholderDetail.setText(detailRes)
    }

    companion object {
        private const val EXTRA_TITLE = "extra_title"
        private const val EXTRA_ICON = "extra_icon"
        private const val EXTRA_DETAIL = "extra_detail"

        fun createIntent(
            context: Context,
            @StringRes titleRes: Int,
            @DrawableRes iconRes: Int,
            @StringRes detailRes: Int,
        ): Intent = Intent(context, PlaceholderActivity::class.java)
            .putExtra(EXTRA_TITLE, titleRes)
            .putExtra(EXTRA_ICON, iconRes)
            .putExtra(EXTRA_DETAIL, detailRes)
    }
}
