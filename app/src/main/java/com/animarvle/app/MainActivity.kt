package com.animarvle.app

import android.content.res.ColorStateList
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import androidx.navigation.fragment.NavHostFragment
import android.view.ViewGroup
import androidx.core.view.isVisible
import android.graphics.Color
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.navigation.NavGraph.Companion.findStartDestination
import com.animarvle.app.databinding.ActivityMainBinding
import com.animarvle.app.ui.theme.AppTheme
import androidx.lifecycle.lifecycleScope
import com.animarvle.app.data.updater.AppUpdateRepository
import com.animarvle.app.ui.updater.UpdateBottomSheet
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    private val topLevelDestinations = setOf(
        R.id.homeFragment,
        R.id.scheduleFragment,
        R.id.myListFragment,
        R.id.downloadFragment,
        R.id.profileFragment,
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        // Palette overlay must be applied before the view is inflated so the
        // accent and background come from the chosen theme (PROMPT §5).
        setTheme(AppTheme.overlayFor(this))
        super.onCreate(savedInstanceState)

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.bottomNavContainer) { _, insets ->
            val bottom = insets.getInsets(WindowInsetsCompat.Type.navigationBars()).bottom
            binding.bottomNavInsetSpacer.layoutParams = binding.bottomNavInsetSpacer.layoutParams.apply {
                height = bottom
            }
            insets
        }

        // Borderless frosted-glass backdrop on Bottom Navigation Container matching AniVortex
        binding.bottomNavContainer.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
            com.animarvle.app.ui.player.VortexBlurHelper.applyBottomNavBlur(
                bottomNavContainer = binding.bottomNavContainer
            )
        }

        val navHost = supportFragmentManager
            .findFragmentById(binding.navHost.id) as NavHostFragment
        val navController = navHost.navController

        val accountRepo = (application as AnimarvleApp).container.account
        if (!accountRepo.isOnboardingCompleted() && savedInstanceState == null) {
            val graph = navController.navInflater.inflate(R.navigation.nav_main)
            graph.setStartDestination(R.id.welcomeFragment)
            navController.graph = graph
        }

        // Setup bottom nav tabs matching AniVortex reference
        data class NavTabItem(
            val view: View,
            val destId: Int,
            val icon: ImageView,
            val label: TextView,
            val indicator: View,
        )

        val navTabs = listOf(
            NavTabItem(binding.navItemHome, R.id.homeFragment, binding.navIconHome, binding.navLabelHome, binding.navIndicatorHome),
            NavTabItem(binding.navItemSchedule, R.id.scheduleFragment, binding.navIconSchedule, binding.navLabelSchedule, binding.navIndicatorSchedule),
            NavTabItem(binding.navItemMyList, R.id.myListFragment, binding.navIconMyList, binding.navLabelMyList, binding.navIndicatorMyList),
            NavTabItem(binding.navItemDownload, R.id.downloadFragment, binding.navIconDownload, binding.navLabelDownload, binding.navIndicatorDownload),
            NavTabItem(binding.navItemProfile, R.id.profileFragment, binding.navIconProfile, binding.navLabelProfile, binding.navIndicatorProfile),
        )

        navTabs.forEach { tab ->
            tab.view.setOnClickListener { navigateToTab(tab.destId) }
        }

        // Bottom nav stays visible exclusively on top-level root tabs (Home, Schedule, My List, Download, Profile).
        // It disappears on child, detail, player, search, and settings flows for maximum immersion and screen space.
        navHost.navController.addOnDestinationChangedListener { _, destination, _ ->
            val isTopLevel = destination.id in topLevelDestinations
            binding.bottomNavContainer.isVisible = isTopLevel

            // Enforce portrait mode across entire app; PlayerFragment is the sole exception
            if (destination.id != R.id.playerFragment) {
                requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            }

            val activeIconColor = AppTheme.accent(this)
            val inactiveIconColor = Color.parseColor("#B8FFFFFF")
            val activeTextColor = AppTheme.accent(this)
            val inactiveTextColor = Color.parseColor("#C8C8D4")

            navTabs.forEach { tab ->
                val isSelected = destination.id == tab.destId
                tab.icon.setBackgroundResource(if (isSelected) R.drawable.bg_nav_icon_pill else 0)
                tab.icon.imageTintList = ColorStateList.valueOf(if (isSelected) activeIconColor else inactiveIconColor)
                tab.label.setTextColor(if (isSelected) activeTextColor else inactiveTextColor)
                tab.label.setTypeface(
                    null,
                    if (isSelected) android.graphics.Typeface.BOLD else android.graphics.Typeface.NORMAL
                )
                tab.indicator.visibility = View.GONE
            }
        }

        val targetMediaId = intent?.getLongExtra("mediaId", -1L) ?: -1L
        val targetMediaType = intent?.getStringExtra("mediaType")
        val targetProvider = com.animarvle.app.data.MetadataIdentity.normalizeProvider(
            intent?.getStringExtra("metadataProvider")
        )
        val targetTitle = intent?.getStringExtra("expectedTitle")
        if (targetMediaId > 0) {
            val args = Bundle().apply {
                putLong("mediaId", targetMediaId)
                if (!targetMediaType.isNullOrBlank()) {
                    putString("mediaType", targetMediaType)
                }
                if (targetProvider != null) {
                    putString("metadataProvider", targetProvider)
                    putBoolean("preferTmdb", targetProvider == com.animarvle.app.data.MetadataIdentity.PROVIDER_TMDB)
                } else if (intent?.hasExtra("preferTmdb") == true) {
                    putBoolean("preferTmdb", intent.getBooleanExtra("preferTmdb", false))
                } else {
                    putBoolean("providerAmbiguous", true)
                }
                if (!targetTitle.isNullOrBlank()) {
                    putString("expectedTitle", targetTitle)
                }
            }
            navHost.navController.navigate(R.id.detailsFragment, args)
        }

        if (intent?.getStringExtra("navigateTo") == "downloadFragment") {
            navHost.navController.navigate(R.id.downloadFragment)
        }

        // Request notification & storage permissions for video downloads (.mkv, .mp4)
        val missingPermissions = com.animarvle.app.ui.download.DownloadStorageHelper.getMissingPermissions(this)
        if (missingPermissions.isNotEmpty()) {
            androidx.core.app.ActivityCompat.requestPermissions(
                this,
                missingPermissions,
                com.animarvle.app.ui.download.DownloadStorageHelper.STORAGE_PERMISSION_REQUEST_CODE,
            )
        }

        if (savedInstanceState == null) {
            runSplashAnimation()
            if (AppUpdateRepository.isCheckOnLaunchEnabled(this)) {
                checkUpdatesOnLaunch()
            }
        }
    }

    fun navigateToTab(destId: Int) {
        val navHost = supportFragmentManager
            .findFragmentById(binding.navHost.id) as? NavHostFragment ?: return
        val navController = navHost.navController
        if (navController.currentDestination?.id == destId) return
        val navOptions = androidx.navigation.NavOptions.Builder()
            .setLaunchSingleTop(true)
            .setRestoreState(true)
            .setPopUpTo(navController.graph.findStartDestination().id, inclusive = false, saveState = true)
            .build()
        navController.navigate(destId, null, navOptions)
    }

    fun setBottomNavVisible(visible: Boolean) {
        val navHost = supportFragmentManager
            .findFragmentById(binding.navHost.id) as? NavHostFragment ?: return
        val currentDestId = navHost.navController.currentDestination?.id
        val isTopLevel = currentDestId in topLevelDestinations
        binding.bottomNavContainer.isVisible = visible && isTopLevel
    }

    private fun runSplashAnimation() {
        binding.splashOverlay.isVisible = true
        binding.splashOverlay.alpha = 1f
        binding.splashLogo.alpha = 0f
        binding.splashLogo.scaleX = 0.85f
        binding.splashLogo.scaleY = 0.85f
        binding.splashLoader.alpha = 0f

        // Step 1: Animate brand logo in
        binding.splashLogo.animate()
            .alpha(1f)
            .scaleX(1f)
            .scaleY(1f)
            .setDuration(400L)
            .withEndAction {
                // Step 2: Show circular progress indicator spinning beneath logo
                binding.splashLoader.animate()
                    .alpha(1f)
                    .setDuration(300L)
                    .start()

                // Step 3: Transition to app smoothly after warming up
                binding.splashOverlay.postDelayed({
                    binding.splashOverlay.animate()
                        .alpha(0f)
                        .setDuration(350L)
                        .withEndAction {
                            binding.splashOverlay.isVisible = false
                        }
                        .start()
                }, 1100L)
            }
            .start()
    }

    private fun checkUpdatesOnLaunch() {
        lifecycleScope.launch {
            // Delay until splash animation completes so user sees the reminder cleanly on top of loaded UI
            delay(1800L)
            if (isFinishing || isDestroyed) return@launch

            val result = AppUpdateRepository.checkForUpdate(this@MainActivity)
            if (isFinishing || isDestroyed) return@launch

            if (result.isSuccess) {
                val info = result.getOrNull()
                if (info != null && info.hasUpdate) {
                    val isSkipped = AppUpdateRepository.isVersionSkipped(this@MainActivity, info.versionCode)
                    if (!isSkipped && !supportFragmentManager.isStateSaved) {
                        UpdateBottomSheet.newInstance(info).show(
                            supportFragmentManager,
                            UpdateBottomSheet.TAG
                        )
                    }
                }
            }
        }
    }
}