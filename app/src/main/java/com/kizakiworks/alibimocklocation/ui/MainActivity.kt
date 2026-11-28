package com.kizakiworks.alibimocklocation.ui

import android.content.Intent
import android.content.SharedPreferences
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.content.res.Resources
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.DecelerateInterpolator
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.PopupWindow
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.content.ContextCompat
import androidx.core.os.LocaleListCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import com.google.android.material.card.MaterialCardView
import com.google.android.material.materialswitch.MaterialSwitch
import com.kizakiworks.alibimocklocation.AlibiApp
import com.kizakiworks.alibimocklocation.BuildConfig
import com.kizakiworks.alibimocklocation.R
import com.kizakiworks.alibimocklocation.config.ModuleConfig
import io.github.libxposed.service.XposedService

class MainActivity : AppCompatActivity() {

    private var remotePrefs: SharedPreferences? = null

    private val serviceListener: (XposedService?) -> Unit = { service ->
        runOnUiThread {
            if (!isFinishing && !isDestroyed) {
                applyServiceState(service)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setupEdgeToEdge()
        setContentView(R.layout.activity_main)
        applySystemBarInsets()
        setupLanguageSwitcher()
        setupInfoHints()
        setupSelfCheck()
        setupSisterCard()
        setupFooter()
        AlibiApp.addServiceListener(serviceListener)
    }

    private var localizedResources: Resources? = null

    private fun activeRes(): Resources = localizedResources ?: resources

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        val res = createConfigurationContext(newConfig).resources
        localizedResources = res
        val content = findViewById<View>(R.id.contentContainer)
        content.alpha = 0.92f
        applyLocalizedTexts(res)
        applyServiceState(AlibiApp.currentService, res)
        refreshSisterCard(res)
        content.animate()
            .alpha(1f)
            .setDuration(110L)
            .setInterpolator(DecelerateInterpolator())
            .start()
    }

    override fun onResume() {
        super.onResume()
        refreshSelfCheck()
        refreshSisterCard()
    }

    override fun onDestroy() {
        AlibiApp.removeServiceListener(serviceListener)
        super.onDestroy()
    }

    private fun setupEdgeToEdge() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val isNight = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = !isNight
            isAppearanceLightNavigationBars = !isNight
        }
    }

    private fun applySystemBarInsets() {
        val container = findViewById<View>(R.id.contentContainer)
        val initialLeft = container.paddingLeft
        val initialTop = container.paddingTop
        val initialRight = container.paddingRight
        val initialBottom = container.paddingBottom

        ViewCompat.setOnApplyWindowInsetsListener(container) { view, windowInsets ->
            val bars = windowInsets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            view.updatePadding(
                left = initialLeft + bars.left,
                top = initialTop + bars.top,
                right = initialRight + bars.right,
                bottom = initialBottom + bars.bottom
            )
            windowInsets
        }
    }

    private fun setupLanguageSwitcher() {
        val badgeView = findViewById<TextView>(R.id.tvLanguageBadge)
        badgeView.setText(resolveCurrentLanguageBadgeRes())

        val btnLanguage = findViewById<View>(R.id.btnLanguage)
        btnLanguage.setOnClickListener {
            showLanguageDropdown(btnLanguage)
        }
    }

    private fun resolveCurrentLanguageTag(): String {
        val locales = AppCompatDelegate.getApplicationLocales()
        if (locales.isEmpty) return LANG_SYSTEM
        val tag = locales.toLanguageTags()
        return when {
            tag.startsWith("zh-TW", ignoreCase = true) ||
                tag.startsWith("zh-Hant", ignoreCase = true) -> LANG_ZH_TW
            tag.startsWith("zh-CN", ignoreCase = true) ||
                tag.startsWith("zh-Hans", ignoreCase = true) -> LANG_ZH_CN
            tag.startsWith("en", ignoreCase = true) -> LANG_EN
            else -> LANG_SYSTEM
        }
    }

    private fun resolveCurrentLanguageBadgeRes(): Int = when (resolveCurrentLanguageTag()) {
        LANG_ZH_TW -> R.string.language_badge_zh_tw
        LANG_ZH_CN -> R.string.language_badge_zh_cn
        LANG_EN -> R.string.language_badge_en
        else -> R.string.language_badge_system
    }

    private fun showLanguageDropdown(anchor: View) {
        val res = activeRes()
        val tags = arrayOf(LANG_SYSTEM, LANG_ZH_TW, LANG_ZH_CN, LANG_EN)
        val labels = arrayOf(
            res.getString(R.string.language_option_system),
            res.getString(R.string.language_option_zh_tw),
            res.getString(R.string.language_option_zh_cn),
            res.getString(R.string.language_option_en)
        )
        val currentTag = resolveCurrentLanguageTag()

        val density = resources.displayMetrics.density
        val contentView = LayoutInflater.from(this).inflate(R.layout.popup_language_menu, null)
        val card = contentView.findViewById<View>(R.id.cardLanguagePopup)
        val itemsContainer = contentView.findViewById<LinearLayout>(R.id.containerLanguageItems)

        val popupWindow = PopupWindow(
            contentView,
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
            true
        ).apply {
            isOutsideTouchable = true
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            elevation = 0f
        }

        val activeBgColor = ContextCompat.getColor(this, R.color.brand_primary_container)
        val activeTextColor = ContextCompat.getColor(this, R.color.brand_primary)
        val normalTextColor = ContextCompat.getColor(this, R.color.text_primary)
        val itemRadius = 14f * density

        tags.forEachIndexed { index, tag ->
            val isSelected = tag == currentTag
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                val hPad = (12 * density).toInt()
                val vPad = (10 * density).toInt()
                setPadding(hPad, vPad, hPad, vPad)
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply {
                    if (index > 0) topMargin = (2 * density).toInt()
                }
                background = GradientDrawable().apply {
                    cornerRadius = itemRadius
                    setColor(if (isSelected) activeBgColor else Color.TRANSPARENT)
                }
                isClickable = true
                isFocusable = true
            }

            val labelView = TextView(this).apply {
                text = labels[index]
                textSize = 14f
                setTextColor(if (isSelected) activeTextColor else normalTextColor)
                setTypeface(null, if (isSelected) Typeface.BOLD else Typeface.NORMAL)
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            }
            row.addView(labelView)

            if (isSelected) {
                val dot = View(this).apply {
                    val size = (7 * density).toInt()
                    layoutParams = LinearLayout.LayoutParams(size, size)
                    background = GradientDrawable().apply {
                        shape = GradientDrawable.OVAL
                        setColor(activeTextColor)
                    }
                }
                row.addView(dot)
            }

            row.setOnClickListener {
                popupWindow.dismiss()
                if (tag != currentTag) {
                    val targetLocales = if (tag == LANG_SYSTEM) {
                        LocaleListCompat.getEmptyLocaleList()
                    } else {
                        LocaleListCompat.forLanguageTags(tag)
                    }
                    AppCompatDelegate.setApplicationLocales(targetLocales)
                }
            }

            itemsContainer.addView(row)
        }

        contentView.measure(
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        )
        val popupWidth = contentView.measuredWidth
        val shadowPad = (6 * density).toInt()
        val xOffset = anchor.width - popupWidth + shadowPad
        val yOffset = (2 * density).toInt()

        popupWindow.showAsDropDown(anchor, xOffset, yOffset)

        card.pivotX = card.measuredWidth.toFloat()
        card.pivotY = 0f
        card.scaleX = 0.92f
        card.scaleY = 0.85f
        card.alpha = 0f
        card.animate()
            .scaleX(1f)
            .scaleY(1f)
            .alpha(1f)
            .setDuration(150L)
            .setInterpolator(DecelerateInterpolator())
            .start()
    }

    private fun setupInfoHints() {
        bindInfoHint(
            R.id.btnInfoHideMockLocation,
            R.string.pref_hide_mock_location_title,
            R.string.pref_hide_mock_location_summary
        )
        bindInfoHint(
            R.id.btnInfoHideMockSettings,
            R.string.pref_hide_mock_settings_title,
            R.string.pref_hide_mock_settings_summary
        )
        bindInfoHint(
            R.id.btnInfoHideMockPackages,
            R.string.pref_hide_mock_packages_title,
            R.string.pref_hide_mock_packages_summary
        )
        bindInfoHint(
            R.id.btnInfoHideDevOptions,
            R.string.pref_hide_dev_options_title,
            R.string.pref_hide_dev_options_summary
        )
        bindInfoHint(
            R.id.btnInfoVerboseLogging,
            R.string.pref_verbose_logging_title,
            R.string.pref_verbose_logging_summary
        )
    }

    private fun bindInfoHint(buttonId: Int, titleRes: Int, summaryRes: Int) {
        val btn = findViewById<View>(buttonId)
        btn.setOnClickListener {
            showInfoHintPopup(btn, titleRes, summaryRes)
        }
    }

    private fun showInfoHintPopup(anchor: View, titleRes: Int, summaryRes: Int) {
        val res = activeRes()
        val density = resources.displayMetrics.density
        val screenWidth = resources.displayMetrics.widthPixels
        val screenHeight = resources.displayMetrics.heightPixels

        val contentView = LayoutInflater.from(this).inflate(R.layout.popup_info_hint, null)
        val card = contentView.findViewById<View>(R.id.cardInfoHintPopup)
        contentView.findViewById<TextView>(R.id.tvHintTitle).text = res.getString(titleRes)
        contentView.findViewById<TextView>(R.id.tvHintBody).text = res.getString(summaryRes)

        val popupWindow = PopupWindow(
            contentView,
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
            true
        ).apply {
            isOutsideTouchable = true
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            elevation = 0f
        }

        contentView.measure(
            View.MeasureSpec.makeMeasureSpec(screenWidth, View.MeasureSpec.AT_MOST),
            View.MeasureSpec.makeMeasureSpec(screenHeight, View.MeasureSpec.AT_MOST)
        )
        val popupWidth = contentView.measuredWidth
        val popupHeight = contentView.measuredHeight

        val anchorLoc = IntArray(2)
        anchor.getLocationInWindow(anchorLoc)
        val anchorCenterX = anchorLoc[0] + anchor.width / 2
        val gap = (6 * density).toInt()
        val bottomSafeMargin = (28 * density).toInt()

        val x = ((screenWidth - popupWidth) / 2).coerceAtLeast(0)
        val fitsBelow = anchorLoc[1] + anchor.height + gap + popupHeight + bottomSafeMargin <= screenHeight
        val y = if (fitsBelow) {
            anchorLoc[1] + anchor.height + gap
        } else {
            (anchorLoc[1] - popupHeight - gap).coerceAtLeast((36 * density).toInt())
        }

        popupWindow.showAtLocation(window.decorView, Gravity.NO_GRAVITY, x, y)

        val shadowPad = 8f * density
        card.pivotX = (anchorCenterX - x - shadowPad).coerceIn(0f, card.measuredWidth.toFloat())
        card.pivotY = if (fitsBelow) 0f else card.measuredHeight.toFloat()
        card.scaleX = 0.92f
        card.scaleY = 0.88f
        card.alpha = 0f
        card.animate()
            .scaleX(1f)
            .scaleY(1f)
            .alpha(1f)
            .setDuration(140L)
            .setInterpolator(DecelerateInterpolator())
            .start()
    }

    private fun setupSelfCheck() {
        val refreshIcon = findViewById<View>(R.id.ivRefreshIcon)
        findViewById<View>(R.id.btnRefreshCheck).setOnClickListener {
            refreshIcon.animate()
                .rotationBy(360f)
                .setDuration(360L)
                .setInterpolator(DecelerateInterpolator())
                .start()
            refreshSelfCheck()
        }
        findViewById<View>(R.id.rowCheckMockApp).setOnClickListener {
            openDeveloperOptions()
        }
        refreshSelfCheck()
    }

    private fun openDeveloperOptions() {
        val opened = runCatching {
            startActivity(Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS))
        }.isSuccess
        if (!opened) {
            runCatching {
                startActivity(Intent(Settings.ACTION_SETTINGS))
            }
        }
    }

    private fun applyLocalizedTexts(res: Resources) {
        findViewById<TextView>(R.id.tvAppSubtitle).text = res.getString(R.string.app_subtitle)
        findViewById<View>(R.id.btnLanguage).contentDescription = res.getString(R.string.language_button_desc)
        findViewById<TextView>(R.id.tvLanguageBadge).text = res.getString(resolveCurrentLanguageBadgeRes())

        findViewById<TextView>(R.id.tvSectionProtection).text = res.getString(R.string.section_protection)
        findViewById<TextView>(R.id.tvTitleHideMockLocation).text = res.getString(R.string.pref_hide_mock_location_title)
        findViewById<TextView>(R.id.tvTitleHideMockSettings).text = res.getString(R.string.pref_hide_mock_settings_title)
        findViewById<TextView>(R.id.tvTitleHideMockPackages).text = res.getString(R.string.pref_hide_mock_packages_title)
        findViewById<TextView>(R.id.tvTitleHideDevOptions).text = res.getString(R.string.pref_hide_dev_options_title)
        findViewById<TextView>(R.id.tvBadgeOptional).text = res.getString(R.string.badge_optional)

        findViewById<TextView>(R.id.tvSectionDiagnostics).text = res.getString(R.string.section_diagnostics)
        findViewById<TextView>(R.id.tvTitleVerboseLogging).text = res.getString(R.string.pref_verbose_logging_title)

        val infoDesc = res.getString(R.string.info_hint_desc)
        listOf(
            R.id.btnInfoHideMockLocation,
            R.id.btnInfoHideMockSettings,
            R.id.btnInfoHideMockPackages,
            R.id.btnInfoHideDevOptions,
            R.id.btnInfoVerboseLogging
        ).forEach { id -> findViewById<View>(id).contentDescription = infoDesc }

        findViewById<TextView>(R.id.tvSectionSelfCheck).text = res.getString(R.string.section_self_check)
        findViewById<View>(R.id.btnRefreshCheck).contentDescription = res.getString(R.string.self_check_refresh_desc)
        findViewById<TextView>(R.id.tvRefreshCheck).text = res.getString(R.string.self_check_refresh)
        findViewById<TextView>(R.id.tvLabelScope).text = res.getString(R.string.check_label_scope)
        findViewById<TextView>(R.id.tvLabelMockApp).text = res.getString(R.string.check_label_mock_app)
        findViewById<TextView>(R.id.tvLabelSettingsMock).text = res.getString(R.string.check_label_settings_mock)
        findViewById<TextView>(R.id.tvLabelAppOpsMock).text = res.getString(R.string.check_label_appops_mock)
        findViewById<TextView>(R.id.tvLabelDevOptions).text = res.getString(R.string.check_label_dev_options)
        findViewById<TextView>(R.id.tvSelfCheckHint).text = res.getString(R.string.self_check_hint)
        findViewById<TextView>(R.id.tvSectionCompanion).text = res.getString(R.string.section_companion)

        findViewById<View>(R.id.btnGithubRepo).contentDescription = res.getString(R.string.footer_github_desc)
        findViewById<TextView>(R.id.tvFooterGithub).text = res.getString(R.string.footer_github_label)
        findViewById<TextView>(R.id.tvFooterVersion).text =
            res.getString(R.string.footer_version_format, BuildConfig.VERSION_NAME)
        findViewById<View>(R.id.btnAuthorProfile).contentDescription = res.getString(R.string.footer_author_desc)
        findViewById<TextView>(R.id.tvFooterAuthor).text = res.getString(R.string.footer_author_label)
    }

    private fun refreshSelfCheck(res: Resources = activeRes()) {
        val service = AlibiApp.currentService
        val scope = if (service != null) {
            runCatching { service.scope }.getOrDefault(emptyList())
                .filter { it.isNotBlank() && it != ModuleConfig.MODULE_PACKAGE }
        } else {
            emptyList()
        }

        refreshScopeBadge(service, scope, res)

        val result = SelfCheckRunner.run(this)
        refreshMockAppBadge(service, scope, result.mockApps, res)

        applyCheckBadge(
            pillView = findViewById(R.id.pillCheckSettingsMock),
            dotView = findViewById(R.id.dotCheckSettingsMock),
            textView = findViewById(R.id.tvCheckSettingsMock),
            state = if (!result.settingsMockDetected) BadgeState.OK else BadgeState.WARN,
            text = res.getString(
                if (!result.settingsMockDetected) R.string.check_state_clean else R.string.check_state_detected
            )
        )
        applyCheckBadge(
            pillView = findViewById(R.id.pillCheckAppOpsMock),
            dotView = findViewById(R.id.dotCheckAppOpsMock),
            textView = findViewById(R.id.tvCheckAppOpsMock),
            state = if (!result.appOpsMockAllowed) BadgeState.OK else BadgeState.WARN,
            text = res.getString(
                if (!result.appOpsMockAllowed) R.string.check_state_denied else R.string.check_state_allowed
            )
        )
        applyCheckBadge(
            pillView = findViewById(R.id.pillCheckDevOptions),
            dotView = findViewById(R.id.dotCheckDevOptions),
            textView = findViewById(R.id.tvCheckDevOptions),
            state = if (!result.devOptionsEnabled) BadgeState.OK else BadgeState.NEUTRAL,
            text = res.getString(
                if (!result.devOptionsEnabled) R.string.check_state_dev_off else R.string.check_state_dev_on
            )
        )
    }

    private fun refreshMockAppBadge(
        service: XposedService?,
        scope: List<String>,
        mockApps: List<MockAppInfo>,
        res: Resources
    ) {
        val pillView = findViewById<View>(R.id.pillCheckMockApp)
        val dotView = findViewById<View>(R.id.dotCheckMockApp)
        val textView = findViewById<TextView>(R.id.tvCheckMockApp)
        val detailView = findViewById<TextView>(R.id.tvMockAppDetail)

        if (mockApps.isEmpty()) {
            applyCheckBadge(
                pillView,
                dotView,
                textView,
                BadgeState.NEUTRAL,
                res.getString(R.string.check_mock_app_none)
            )
            detailView.visibility = View.GONE
            return
        }

        val summary = mockApps.take(2).joinToString(", ") { app ->
            if (app.label == app.packageName) app.packageName else "${app.label} (${app.packageName})"
        }
        detailView.text = if (mockApps.size > 2) {
            res.getString(R.string.check_scope_more_format, summary, mockApps.size)
        } else {
            summary
        }
        detailView.visibility = View.VISIBLE

        val mockPkgSet = mockApps.mapTo(HashSet()) { it.packageName }
        val accidentallyHookedMockApp = scope.any { it in mockPkgSet }
        if (accidentallyHookedMockApp) {
            applyCheckBadge(
                pillView,
                dotView,
                textView,
                BadgeState.WARN,
                res.getString(R.string.check_mock_app_in_scope)
            )
            return
        }

        val prefs = remotePrefs
        if (service == null || prefs == null || scope.isEmpty()) {
            applyCheckBadge(
                pillView,
                dotView,
                textView,
                BadgeState.WARN,
                res.getString(R.string.check_mock_app_exposed)
            )
            return
        }

        val hideLoc = runCatching {
            prefs.getBoolean(ModuleConfig.KEY_HIDE_MOCK_LOCATION, ModuleConfig.DEFAULT_HIDE_MOCK_LOCATION)
        }.getOrDefault(ModuleConfig.DEFAULT_HIDE_MOCK_LOCATION)
        val hideSet = runCatching {
            prefs.getBoolean(ModuleConfig.KEY_HIDE_MOCK_SETTINGS, ModuleConfig.DEFAULT_HIDE_MOCK_SETTINGS)
        }.getOrDefault(ModuleConfig.DEFAULT_HIDE_MOCK_SETTINGS)
        val hidePkg = runCatching {
            prefs.getBoolean(ModuleConfig.KEY_HIDE_MOCK_PACKAGES, ModuleConfig.DEFAULT_HIDE_MOCK_PACKAGES)
        }.getOrDefault(ModuleConfig.DEFAULT_HIDE_MOCK_PACKAGES)

        if (hideLoc && hideSet && hidePkg) {
            applyCheckBadge(
                pillView,
                dotView,
                textView,
                BadgeState.OK,
                res.getString(R.string.check_mock_app_evaded)
            )
        } else {
            applyCheckBadge(
                pillView,
                dotView,
                textView,
                BadgeState.WARN,
                res.getString(R.string.check_mock_app_partial)
            )
        }
    }

    private fun refreshScopeBadge(service: XposedService?, scope: List<String>, res: Resources) {
        val pillView = findViewById<View>(R.id.pillCheckScope)
        val dotView = findViewById<View>(R.id.dotCheckScope)
        val textView = findViewById<TextView>(R.id.tvCheckScope)
        val packagesView = findViewById<TextView>(R.id.tvScopePackages)

        if (service == null) {
            applyCheckBadge(
                pillView,
                dotView,
                textView,
                BadgeState.NEUTRAL,
                res.getString(R.string.check_scope_disconnected)
            )
            packagesView.visibility = View.GONE
            return
        }

        if (scope.isEmpty()) {
            applyCheckBadge(
                pillView,
                dotView,
                textView,
                BadgeState.WARN,
                res.getString(R.string.check_scope_empty)
            )
            packagesView.visibility = View.GONE
        } else {
            applyCheckBadge(
                pillView,
                dotView,
                textView,
                BadgeState.OK,
                res.getString(R.string.check_scope_active_format, scope.size)
            )
            val preview = scope.take(3).joinToString(", ")
            packagesView.text = if (scope.size > 3) {
                res.getString(R.string.check_scope_more_format, preview, scope.size)
            } else {
                preview
            }
            packagesView.visibility = View.VISIBLE
        }
    }

    private enum class BadgeState { OK, WARN, NEUTRAL }

    private fun applyCheckBadge(
        pillView: View,
        dotView: View,
        textView: TextView,
        state: BadgeState,
        text: String
    ) {
        textView.text = text
        val (bgRes, textRes, dotRes) = when (state) {
            BadgeState.OK -> Triple(R.color.check_ok_bg, R.color.check_ok_text, R.color.check_ok_dot)
            BadgeState.WARN -> Triple(R.color.check_warn_bg, R.color.check_warn_text, R.color.check_warn_dot)
            BadgeState.NEUTRAL -> Triple(R.color.check_neutral_bg, R.color.check_neutral_text, R.color.text_tertiary)
        }
        pillView.backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(this, bgRes))
        dotView.backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(this, dotRes))
        textView.setTextColor(ContextCompat.getColor(this, textRes))
    }

    private fun setupSisterCard() {
        findViewById<View>(R.id.cardSisterPlacebo).setOnClickListener {
            val launchIntent = packageManager.getLaunchIntentForPackage(SISTER_PLACEBO_PACKAGE)
            if (launchIntent != null) {
                runCatching { startActivity(launchIntent) }
            } else {
                openExternalUrl(URL_SISTER_PLACEBO)
            }
        }
        refreshSisterCard()
    }

    private fun refreshSisterCard(res: Resources = activeRes()) {
        val isInstalled = runCatching {
            packageManager.getLaunchIntentForPackage(SISTER_PLACEBO_PACKAGE) != null
        }.getOrDefault(false)

        val pillBadge = findViewById<View>(R.id.pillSisterBadge)
        val dotBadge = findViewById<View>(R.id.dotSisterBadge)
        val tvBadge = findViewById<TextView>(R.id.tvSisterBadge)
        val tvSummary = findViewById<TextView>(R.id.tvSisterSummary)
        val tvAction = findViewById<TextView>(R.id.tvSisterAction)

        if (isInstalled) {
            tvBadge.text = res.getString(R.string.sister_placebo_badge_installed)
            tvSummary.text = res.getString(R.string.sister_placebo_summary_installed)
            tvAction.text = res.getString(R.string.sister_placebo_action_open)
            pillBadge.backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(this, R.color.check_ok_bg))
            dotBadge.backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(this, R.color.check_ok_dot))
            tvBadge.setTextColor(ContextCompat.getColor(this, R.color.check_ok_text))
        } else {
            tvBadge.text = res.getString(R.string.sister_placebo_badge_recommended)
            tvSummary.text = res.getString(R.string.sister_placebo_summary_install)
            tvAction.text = res.getString(R.string.sister_placebo_action_get)
            pillBadge.backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(this, R.color.badge_settings_bg))
            dotBadge.backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(this, R.color.badge_settings_fg))
            tvBadge.setTextColor(ContextCompat.getColor(this, R.color.badge_settings_fg))
        }
    }

    private fun setupFooter() {
        findViewById<TextView>(R.id.tvFooterVersion).text =
            getString(R.string.footer_version_format, BuildConfig.VERSION_NAME)

        findViewById<View>(R.id.btnGithubRepo).setOnClickListener {
            openExternalUrl(URL_GITHUB_REPO)
        }
        findViewById<View>(R.id.btnAuthorProfile).setOnClickListener {
            openExternalUrl(URL_AUTHOR_PROFILE)
        }
    }

    private fun openExternalUrl(url: String) {
        runCatching {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }
    }

    private fun applyServiceState(service: XposedService?, res: Resources = activeRes()) {
        val card = findViewById<MaterialCardView>(R.id.cardStatus)
        val heroContent = findViewById<View>(R.id.heroContent)
        val iconContainer = findViewById<FrameLayout>(R.id.statusIconContainer)
        val iconView = findViewById<ImageView>(R.id.ivStatusIcon)
        val title = findViewById<TextView>(R.id.tvStatusTitle)
        val pill = findViewById<TextView>(R.id.tvStatusPill)
        val detail = findViewById<TextView>(R.id.tvStatusDetail)

        if (service != null) {
            val frameworkInfo = runCatching {
                "${service.frameworkName} ${service.frameworkVersion} · API ${service.apiVersion}"
            }.getOrDefault("Modern Xposed · API 101+")

            card.strokeColor = ContextCompat.getColor(this, R.color.status_active_stroke)
            heroContent.setBackgroundResource(R.drawable.bg_hero_active)
            iconContainer.backgroundTintList = ColorStateList.valueOf(
                ContextCompat.getColor(this, R.color.status_active_icon_bg)
            )
            iconView.setImageResource(R.drawable.ic_shield_check)
            iconView.imageTintList = ColorStateList.valueOf(
                ContextCompat.getColor(this, R.color.status_active_icon_tint)
            )

            title.text = res.getString(R.string.status_active)
            title.setTextColor(ContextCompat.getColor(this, R.color.status_active_title))

            pill.text = frameworkInfo
            pill.setTextColor(ContextCompat.getColor(this, R.color.status_active_pill_text))
            pill.backgroundTintList = ColorStateList.valueOf(
                ContextCompat.getColor(this, R.color.status_active_pill_bg)
            )

            // Nothing needs doing once active, so the explanation waits behind the info button.
            detail.visibility = View.GONE
            findViewById<View>(R.id.btnInfoStatus).apply {
                visibility = View.VISIBLE
                contentDescription = res.getString(R.string.info_hint_desc)
            }
            bindInfoHint(R.id.btnInfoStatus, R.string.status_active, R.string.status_active_detail)

            remotePrefs = runCatching {
                service.getRemotePreferences(ModuleConfig.PREFS_NAME)
            }.onFailure {
                Toast.makeText(this, res.getString(R.string.prefs_error_world_readable), Toast.LENGTH_LONG).show()
            }.getOrNull()
        } else {
            card.strokeColor = ContextCompat.getColor(this, R.color.status_inactive_stroke)
            heroContent.setBackgroundResource(R.drawable.bg_hero_inactive)
            iconContainer.backgroundTintList = ColorStateList.valueOf(
                ContextCompat.getColor(this, R.color.status_inactive_icon_bg)
            )
            iconView.setImageResource(R.drawable.ic_shield_alert)
            iconView.imageTintList = ColorStateList.valueOf(
                ContextCompat.getColor(this, R.color.status_inactive_icon_tint)
            )

            title.text = res.getString(R.string.status_inactive)
            title.setTextColor(ContextCompat.getColor(this, R.color.status_inactive_title))

            pill.text = res.getString(R.string.status_pill_inactive)
            pill.setTextColor(ContextCompat.getColor(this, R.color.status_inactive_pill_text))
            pill.backgroundTintList = ColorStateList.valueOf(
                ContextCompat.getColor(this, R.color.status_inactive_pill_bg)
            )

            findViewById<View>(R.id.btnInfoStatus).visibility = View.GONE
            detail.visibility = View.VISIBLE
            detail.text = res.getString(R.string.status_inactive_detail)
            detail.setTextColor(ContextCompat.getColor(this, R.color.status_inactive_detail))

            remotePrefs = null
        }

        bindAllSwitches()
        refreshSelfCheck(res)
    }

    private fun bindAllSwitches() {
        bindSwitch(
            R.id.rowHideMockLocation,
            R.id.switchHideMockLocation,
            ModuleConfig.KEY_HIDE_MOCK_LOCATION,
            ModuleConfig.DEFAULT_HIDE_MOCK_LOCATION
        )
        bindSwitch(
            R.id.rowHideMockSettings,
            R.id.switchHideMockSettings,
            ModuleConfig.KEY_HIDE_MOCK_SETTINGS,
            ModuleConfig.DEFAULT_HIDE_MOCK_SETTINGS
        )
        bindSwitch(
            R.id.rowHideMockPackages,
            R.id.switchHideMockPackages,
            ModuleConfig.KEY_HIDE_MOCK_PACKAGES,
            ModuleConfig.DEFAULT_HIDE_MOCK_PACKAGES
        )
        bindSwitch(
            R.id.rowHideDevOptions,
            R.id.switchHideDevOptions,
            ModuleConfig.KEY_HIDE_DEV_OPTIONS,
            ModuleConfig.DEFAULT_HIDE_DEV_OPTIONS
        )
        bindSwitch(
            R.id.rowVerboseLogging,
            R.id.switchVerboseLogging,
            ModuleConfig.KEY_VERBOSE_LOGGING,
            ModuleConfig.DEFAULT_VERBOSE_LOGGING
        )
    }

    private fun bindSwitch(rowId: Int, switchId: Int, key: String, defaultValue: Boolean) {
        val row = findViewById<View>(rowId)
        val sw = findViewById<MaterialSwitch>(switchId)
        sw.setOnCheckedChangeListener(null)

        val prefs = remotePrefs
        if (prefs == null) {
            sw.isChecked = defaultValue
            sw.isEnabled = false
            row.isEnabled = false
            row.alpha = 0.88f
            row.setOnClickListener(null)
            return
        }

        sw.isEnabled = true
        row.isEnabled = true
        row.alpha = 1f
        sw.isChecked = runCatching { prefs.getBoolean(key, defaultValue) }.getOrDefault(defaultValue)
        sw.setOnCheckedChangeListener { _, isChecked ->
            runCatching { prefs.edit().putBoolean(key, isChecked).apply() }
            refreshSelfCheck()
        }
        row.setOnClickListener {
            sw.toggle()
        }
    }

    companion object {
        private const val LANG_SYSTEM = ""
        private const val LANG_ZH_TW = "zh-TW"
        private const val LANG_ZH_CN = "zh-CN"
        private const val LANG_EN = "en"
        private const val URL_GITHUB_REPO = "https://github.com/kizaki-R/Alibi-Mock-Location"
        private const val URL_AUTHOR_PROFILE = "https://github.com/kizaki-R"
        private const val SISTER_PLACEBO_PACKAGE = "com.kizakiworks.placebolocationaccuracy"
        private const val URL_SISTER_PLACEBO = "https://github.com/kizaki-R/Placebo-Location-Accuracy"
    }
}
