package io.ltirom.mods

import org.ide.lti.sdk.patchmod.Partition
import org.ide.lti.sdk.patchmod.OperationsScope
import org.ide.lti.sdk.patchmod.RomModScope
import org.ide.lti.sdk.patchmod.element
import org.ide.lti.sdk.patchmod.literal
import org.ide.lti.sdk.patchmod.romMod

internal fun p3sMods() = listOf(
    p3sIdentificationMod(),
    p3sOutdoorMode(),
    p3sMultiUser(),
    p3sStaticCarrierLabels(),
    p3sMediaWaveform(),
    p3sNetworkSpeed(),
    p3sSmartViewTileVisibility(),
    p3sHideRemoteSupport(),
    p3sSetupNavigationChoice(),
    p3sSkipRecommendedApps(),
    p3sStaticQuickPanelText(),
)

internal const val STOCK_SYSTEM_UI = "system/system_ext/priv-app/SystemUI/SystemUI.apk"
private const val STOCK_SETTINGS = "system/priv-app/SecSettings/SecSettings.apk"
private const val STOCK_SETUP = "system/priv-app/SecSetupWizard_Global/SecSetupWizard_Global.apk"

internal fun p3sMod(id: String, block: RomModScope.() -> Unit) =
    romMod(PUBLISHER, "p3s-$id", "1.0.0") {
        targetSamsungDevice("p3s", androidVersion = "15", platform = "exynos2100", ssi = "essi", "G998BXXSJHZC2")
        block()
    }

private fun p3sIdentificationMod() = Mod(
    displayName = "Galaxy S21 Ultra ROM identification",
    description = "Adds an LtiRom-specific identification property for the stock Android 15 p3s target.",
    template = p3sMod("rom-identification") {
        operations {
            propertyPatch("rom-target", Partition.SYSTEM, "system/build.prop", "ro.ltirom.target", literal("p3s"))
        }
    },
)

// Feature reference: UN1CA unica/mods/outdoor. The exact method anchor is from stock G998BXXSJHZC2.
private fun p3sOutdoorMode() = Mod(
    displayName = "Outdoor mode",
    description = "Shows Samsung's existing Outdoor mode control in Display settings.",
    template = p3sMod("outdoor-mode") {
        operations { outdoorModePatch() }
    },
)

fun OperationsScope.outdoorModePatch() {
    apkJarPatch("show-outdoor-mode", Partition.SYSTEM, STOCK_SETTINGS) {
        method(
            "Lcom/samsung/android/settings/display/controller/SecOutDoorModePreferenceController;",
            "isAvailable()Z",
        ) {
            replace("xor-int/lit8 p0, p0, 0x1", "const/4 p0, 0x1")
        }
    }
}

// Feature reference: UN1CA unica/mods/multiuser. Preserve Samsung's actual tablet detection on this phone.
private fun p3sMultiUser() = Mod(
    displayName = "Multiple users",
    description = "Enables Samsung's existing multi-user support, with a default maximum of eight users.",
    template = p3sMod("multi-user") {
        operations { multiUserPatch() }
    },
)

fun OperationsScope.multiUserPatch(maximumRegister: String = "v0") {
    apkJarPatch("enable-multi-user", Partition.SYSTEM, "system/framework/framework.jar") {
        val helper = "Lcom/samsung/android/core/pm/multiuser/MultiUserSupportsHelper;"
        method(helper, "<clinit>()V") {
            insertBefore("sput $maximumRegister, $helper->DEFAULT_MAX_USERS:I", "const/16 $maximumRegister, 0x8")
            insertBefore("sput-boolean v0, $helper->DEFAULT_ENABLE_STATUS:Z", "const/4 v0, 0x1")
        }
    }
}

// The stock phone folds system_ext into system. Keep this port to the two carrier-text methods.
private fun p3sStaticCarrierLabels() = Mod(
    displayName = "Static carrier labels",
    description = "Ellipsizes long carrier labels on the lock screen and notification shade instead of scrolling them.",
    template = p3sMod("static-carrier-labels") {
        operations { staticCarrierLabelPatch() }
    },
)

fun OperationsScope.staticCarrierLabelPatch() {
    apkJarPatch("static-carrier-labels", Partition.SYSTEM, STOCK_SYSTEM_UI) {
        val truncateAt = "Landroid/text/TextUtils\$TruncateAt;"
        val marquee = "sget-object p1, $truncateAt->MARQUEE:$truncateAt"
        val end = "sget-object p1, $truncateAt->END:$truncateAt"
        method("Lcom/android/keyguard/CarrierText;", "onVisibilityChanged(Landroid/view/View;I)V") {
            replace(marquee, end)
        }
        method("Lcom/android/systemui/statusbar/phone/SwitchableDoubleShadowTextView;", "onVisibilityAggregated(Z)V") {
            replace(marquee, end)
        }
    }
}

private fun p3sMediaWaveform() = Mod(
    displayName = "Media waveform sampling",
    description = "Uses a 10-pixel sampling step for Samsung's media seek-bar waveform.",
    template = p3sMod("media-waveform") {
        operations { mediaWaveformPatch() }
    },
)

fun OperationsScope.mediaWaveformPatch() {
    apkJarPatch("media-waveform-step", Partition.SYSTEM, STOCK_SYSTEM_UI) {
        val renderer = "Lcom/android/systemui/media/audiovisseekbar/renderer/track/auto/MultiWaveAreaTrackRenderer;"
        method(renderer, "<init>") {
            parameters(
                "Landroid/view/View;",
                "Lcom/android/systemui/media/audiovisseekbar/config/AudioVisSeekBarConfig;",
            )
            insertBefore("iput p1, p0, $renderer->stepX:I", "const/16 p1, 0xa")
        }
    }
}

// Feature reference: UN1CA unica/mods/csc. Keep the shared Samsung CSC feature flags intact.
private fun p3sNetworkSpeed() = Mod(
    displayName = "Status bar network speed",
    description = "Makes Samsung's network speed switch available in Status bar settings.",
    template = p3sMod("network-speed") {
        operations { networkSpeedPatch() }
    },
)

fun OperationsScope.networkSpeedPatch(systemUiRegister: String = "v0", stringOpcode: String = "const-string/jumbo") {
    apkJarPatch("network-speed-settings", Partition.SYSTEM, STOCK_SETTINGS) {
        val controller = "Lcom/samsung/android/settings/notification/StatusBarNetworkSpeedController;"
        method(controller, "<clinit>()V") {
            insertBefore("sput-boolean v0, $controller->SUPPORT_NETWORK_SPEED:Z", "const/4 v0, 0x1")
        }
        val notifications = "Lcom/samsung/android/settings/eternal/provider/items/NotificationsItem;"
        method(notifications, "getValue") {
            replace(
                "if-eqz v0, :cond_1d\n$stringOpcode v0, \"network_speed\"",
                "$stringOpcode v0, \"network_speed\"",
            )
        }
        method(notifications, "setValue") {
            replace(
                "if-eqz v0, :cond_2\n$stringOpcode v0, \"network_speed\"",
                "$stringOpcode v0, \"network_speed\"",
            )
        }
    }
    apkJarPatch("network-speed-indicator", Partition.SYSTEM, STOCK_SYSTEM_UI) {
        val rune = "Lcom/android/systemui/BasicRune;"
        method(rune, "<clinit>()V") {
            insertBefore("sput-boolean $systemUiRegister, $rune->STATUS_REAL_TIME_NETWORK_SPEED:Z", "const/4 $systemUiRegister, 0x1")
        }
    }
}

private fun p3sSmartViewTileVisibility() = Mod(
    displayName = "Smart View tile visibility",
    description = "Enables Samsung's existing Quick Settings option to hide the Smart View tile.",
    template = p3sMod("smart-view-tile") {
        operations { smartViewTilePatch() }
    },
)

fun OperationsScope.smartViewTilePatch(flagRegister: String = "v4") {
    apkJarPatch("smart-view-tile-visibility", Partition.SYSTEM, STOCK_SYSTEM_UI) {
        val rune = "Lcom/android/systemui/QpRune;"
        method(rune, "<clinit>()V") {
            insertBefore("sput-boolean $flagRegister, $rune->QUICK_TILE_HIDE_FROM_BAR:Z", "const/4 $flagRegister, 0x1")
        }
    }
}

private fun p3sHideRemoteSupport() = Mod(
    displayName = "Hide Remote support in Settings",
    description = "Removes the Remote support entry from the Settings homepage.",
    template = p3sMod("hide-remote-support") {
        operations { hideRemoteSupportPatch() }
    },
)

fun OperationsScope.hideRemoteSupportPatch() {
    apkJarPatch("hide-remote-support", Partition.SYSTEM, STOCK_SETTINGS) {
        method(
            "Lcom/samsung/android/settings/homepage/TopLevelRemoteSupportPreferenceController;",
            "getAvailabilityStatus()I",
        ) {
            replace("if-nez v0, :cond_7", "goto/16 :cond_7")
        }
    }
}

// Feature reference: UN1CA unica/mods/setupwizard. Use the stock Android 15 class and method names.
private fun p3sSetupNavigationChoice() = Mod(
    displayName = "Navigation style during setup",
    description = "Offers the existing navigation style choice in Samsung's initial setup flow.",
    template = p3sMod("setup-navigation-choice") {
        operations { setupNavigationChoicePatch() }
    },
)

fun OperationsScope.setupNavigationChoicePatch(sequenceClass: String = "LN2/f;", activityMethod: String = "e") {
    apkJarPatch("setup-navigation-choice", Partition.SYSTEM, STOCK_SETUP) {
        method(sequenceClass, "d(Landroid/content/Context;Z)Ljava/util/ArrayList;") {
            replace(
                "const-string v14, \"navigationbar_setting\"",
                "const-string v14, \"ltirom_navigation_filter_disabled\"",
            )
        }
        method("Lcom/sec/android/app/SecSetupWizard/SecSetupWizardActivity;", "$activityMethod(Ljava/lang/String;)Z") {
            replace(
                "const-string v0, \"navigationbar_setting\"",
                "const-string v0, \"ltirom_navigation_filter_disabled\"",
            )
        }
    }
}

private fun p3sSkipRecommendedApps() = Mod(
    displayName = "Skip Recommended apps during setup",
    description = "Removes the optional Recommended apps screen from Samsung's default setup sequence.",
    template = p3sMod("setup-skip-recommended-apps") {
        operations { skipRecommendedAppsPatch() }
    },
)

fun OperationsScope.skipRecommendedAppsPatch() {
    apkJarPatch("skip-recommended-apps", Partition.SYSTEM, STOCK_SETUP) {
        xml("res/values/arrays.xml") {
            replace(
                element("string-array", "name" to "sequence_list"),
                """
                <string-array name="sequence_list">
                    <item>@string/sequenceitem_sec_account_setup</item>
                    <item>@string/sequenceitem_intelligence_service_agree</item>
                    <item>@string/sequenceitem_sec_bixby_setup</item>
                    <item>@string/sequenceitem_sec_pay_setup</item>
                    <item>@string/sequenceitem_sec_backup_setup</item>
                    <item>@string/sequenceitem_device_based_integration_agreement</item>
                    <item>@string/sequenceitem_alternative_permission</item>
                    <item>@string/sequenceitem_lgutv_home_selection</item>
                    <item>@string/sequenceitem_skt_tphone</item>
                    <item>@string/sequenceitem_skt_account</item>
                    <item>@string/sequenceitem_carrier_location_notice</item>
                    <item>@string/sequenceitem_navigationbar_setup</item>
                    <item>@string/sequenceitem_homescreen_setup</item>
                    <item>@string/sequenceitem_keyboard_setup</item>
                    <item>@string/sequenceitem_darkmode_setup</item>
                    <item>@string/sequenceitem_notice</item>
                    <item>@string/sequenceitem_disclaimer</item>
                    <item>@string/sequenceitem_outro</item>
                </string-array>
                """.trimIndent(),
            )
        }
    }
}

// UN1CA unica/mods/csc. Only enable the Power off lock consumers; don't change the shared country helper.
fun OperationsScope.powerOffLockPatch() {
    apkJarPatch("power-off-lock-setting", Partition.SYSTEM, STOCK_SETTINGS) {
        method("Lcom/samsung/android/settings/security/PowerOffLockPreferenceController;", "getAvailabilityStatus()I") {
            replace(
                "move-result p0\nif-nez p0, :cond_0\ngoto :goto_0",
                "move-result p0\ngoto :cond_0",
            )
        }
    }
    apkJarPatch("power-off-lock-actions", Partition.SYSTEM, STOCK_SYSTEM_UI) {
        method(
            "Lcom/android/systemui/globalactions/presentation/features/GlobalActionFeatures;",
            "isEnabled(Ljava/lang/String;)Z",
        ) {
            val countryCheck = "Lcom/samsung/android/globalactions/util/SystemPropertiesWrapper;->isBrazilianCountryISO()Z"
            insertAfter("invoke-virtual {v0}, $countryCheck\nmove-result v0", "const/4 v0, 0x1")
        }
        method("Lcom/android/systemui/bixby2/controller/DeviceController;", "isSupportPowerOffLock()Z") {
            replace("move-result p0\nreturn p0", "move-result p0\nconst/4 p0, 0x1\nreturn p0")
        }
    }
}
