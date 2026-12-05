package io.ltirom.mods

import org.ide.lti.sdk.patchmod.Partition
import org.ide.lti.sdk.patchmod.literal

/** UN1CA `platform/exynos2100/patches` and `platform/exynos2100/sff.sh` scoped to Exynos 2100 on Samsung Android 16 (`essi`). */
internal fun samsungExynos2100PlatformPatches(): List<Mod> = listOf(
    exynos2100SingleSimMod(),
    exynos2100StockPropsMod(),
    exynos2100FloatingFeaturesMod(),
)

private fun exynos2100SingleSimMod() = samsungPlatformExynos2100Mod(
    id = "exynos2100-singlesim",
    title = "Disable Single SIM hardware override (Exynos 2100)",
    description = "Patches vendor/bin/secril_config_svc for Exynos 2100 dual-SIM / eSIM compatibility on One UI 8+.",
) {
    binaryPatch(
        id = "secril-singlesim-nop",
        partition = Partition.VENDOR,
        path = "bin/secril_config_svc",
        findHex = "40008052",
        replaceHex = "20008052",
    )
}

private fun exynos2100StockPropsMod() = samsungPlatformExynos2100Mod(
    id = "exynos2100-stock-props",
    title = "Exynos 2100 system/product runtime properties",
    description = "Applies UN1CA platform/exynos2100/patches/stock_props: codec2 HAL surface flag, spatializer toggle, and removes FRP property from product build.prop.",
) {
    propertyPatch("prop-codec2-stop-hal", Partition.SYSTEM, "system/build.prop", "debug.codec2.stop_hal_before_surface", literal("1"))
    propertyPatch("prop-audio-spatializer", Partition.SYSTEM, "system/build.prop", "ro.audio.spatializer_enabled", literal("true"))
    propertyDelete("prop-delete-frp-pst", Partition.PRODUCT, "etc/build.prop", "ro.frp.pst")
}

private fun exynos2100FloatingFeaturesMod() = samsungPlatformExynos2100Mod(
    id = "exynos2100-floating-features",
    title = "Exynos 2100 Floating Feature flags",
    description = "Enables USB-PD bypass charging and 360 Lite portrait effects from UN1CA platform/exynos2100/sff.sh.",
) {
    textPatch(
        id = "sff-exynos2100-entries",
        partition = Partition.SYSTEM,
        path = "system/etc/floating_feature.xml",
        context = "</SecFloatingFeatureSet>",
        replacement = literal(
            """
            <SEC_FLOATING_FEATURE_BATTERY_SUPPORT_PASS_THROUGH>TRUE</SEC_FLOATING_FEATURE_BATTERY_SUPPORT_PASS_THROUGH>
            <SEC_FLOATING_FEATURE_GALLERY_CONFIG_LIVEFOCUS_EFFECT_DUAL_BOKEH>BLUR,EFFECT,BIGBOKEH,PORTRAIT,RELIGHT,REFOCUS,LIGHT360,PL_LITE_360</SEC_FLOATING_FEATURE_GALLERY_CONFIG_LIVEFOCUS_EFFECT_DUAL_BOKEH>
        </SecFloatingFeatureSet>
            """.trimIndent(),
        ),
        expectedSha256 = "",
    )
}
