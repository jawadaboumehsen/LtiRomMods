package io.ltirom.mods

import org.ide.lti.core.model.plugin.FileMetadata
import org.ide.lti.sdk.patchmod.Partition
import org.ide.lti.sdk.patchmod.literal
import java.io.File

private val VENDOR_FILE_METADATA = FileMetadata(uid = 0, gid = 0, mode = "0644", label = "u:object_r:vendor_configs_file:s0")
private val SYSTEM_XML_METADATA = FileMetadata(uid = 0, gid = 0, mode = "0644", label = "u:object_r:system_file:s0")

/** UN1CA `target/p3s` layers (`raw_camera`, `camera`, `variants`, `sff.sh`, `camera-feature.xml`, `dvfs/siop_model.xml`, `vintf`). */
internal fun p3sAndroid16Patches(project: File): List<Mod> = listOf(
    p3sRawCameraMod(),
    p3sFloatingFeaturesMod(),
    p3sCameraSsHdrFixMod(),
    p3sVariantsInitMod(),
    p3sDeviceConfigsMod(project),
)

private fun p3sRawCameraMod() = p3sAndroid16Mod(
    id = "raw-camera",
    title = "Galaxy S21 Ultra RAW camera HAL patch",
    description = "Unlocks RAW capture support in vendor libexynoscamera3.so (32-bit and 64-bit) for Galaxy S21 Ultra (p3s).",
) {
    binaryPatch(
        id = "p3s-raw-cam-32",
        partition = Partition.VENDOR,
        path = "lib/libexynoscamera3.so",
        findHex = "f0b12649",
        replaceHex = "00bf2649",
    )
    binaryPatch(
        id = "p3s-raw-cam-64",
        partition = Partition.VENDOR,
        path = "lib64/libexynoscamera3.so",
        findHex = "88020036c10d00b0",
        replaceHex = "1f2003d5c10d00b0",
    )
}

private fun p3sFloatingFeaturesMod() = p3sAndroid16Mod(
    id = "floating-features",
    title = "Galaxy S21 Ultra Floating Feature flags",
    description = "Enables live AOD clock transition flags and Extra Brightness on Galaxy S21 Ultra (p3s).",
) {
    textPatch(
        id = "sff-p3s-entries",
        partition = Partition.SYSTEM,
        path = "system/etc/floating_feature.xml",
        context = "</SecFloatingFeatureSet>",
        replacement = literal(
            """
            <SEC_FLOATING_FEATURE_FRAMEWORK_CONFIG_AOD_ITEM>activeclock=7,aodversion=7,clocktransition,coverboldfont</SEC_FLOATING_FEATURE_FRAMEWORK_CONFIG_AOD_ITEM>
            <SEC_FLOATING_FEATURE_LCD_SUPPORT_EXTRA_BRIGHTNESS>TRUE</SEC_FLOATING_FEATURE_LCD_SUPPORT_EXTRA_BRIGHTNESS>
        </SecFloatingFeatureSet>
            """.trimIndent(),
        ),
        expectedSha256 = "",
    )
}

private fun p3sCameraSsHdrFixMod() = p3sAndroid16Mod(
    id = "camera-sshdr-fix",
    title = "Galaxy S21 Ultra SamsungCamera ArcSsHdrNodeBase NPE fix",
    description = "Stores mLastBundle and mLastPictureImageInfo in ArcSsHdrNodeBase.processPicturePrepare to avoid NullPointerException.",
) {
    apkJarPatch("p3s-camera-sshdr-npe", Partition.SYSTEM, "system/priv-app/SamsungCamera/SamsungCamera.apk") {
        method(
            "Lcom/samsung/android/camera/core2/node/sshdr/arcsoft/ArcSsHdrNodeBase;",
            "processPicturePrepare(Lcom/samsung/android/camera/core2/util/ImageInfo;Lcom/samsung/android/camera/core2/container/ExtraBundle;)V",
        ) {
            insertAfter(
                ".locals 4\n\n    :try_start_0",
                """
                iput-object p2, p0, Lcom/samsung/android/camera/core2/node/sshdr/arcsoft/ArcSsHdrNodeBase;->mLastBundle:Lcom/samsung/android/camera/core2/container/ExtraBundle;

                iput-object p1, p0, Lcom/samsung/android/camera/core2/node/sshdr/arcsoft/ArcSsHdrNodeBase;->mLastPictureImageInfo:Lcom/samsung/android/camera/core2/util/ImageInfo;
                """.trimIndent(),
            )
        }
    }
}

private fun p3sVariantsInitMod() = p3sAndroid16Mod(
    id = "variants-init",
    title = "Galaxy S21 Ultra variant firmware unification init & SELinux rules",
    description = "Installs UN1CA init.p3s.unify.rc and vendor_sepolicy allow rules for G998B/N unified vendor firmware mounts.",
    assets = mapOf("assets/init.p3s.unify.rc" to "assets/samsung/p3s/vendor/etc/init/init.p3s.unify.rc"),
) {
    copy("p3s-unify-rc", "assets/init.p3s.unify.rc", Partition.VENDOR, "etc/init/init.p3s.unify.rc", metadata = VENDOR_FILE_METADATA)
    textPatch(
        id = "p3s-vendor-sepolicy-rules",
        partition = Partition.VENDOR,
        path = "etc/selinux/vendor_sepolicy.cil",
        context = "(typeattributeset base_typeattr_544_30_0 ((and (domain) ((not (coredomain init_30_0 vendor_init_30_0))))))",
        replacement = literal(
            """
            (typeattributeset base_typeattr_544_30_0 ((and (domain) ((not (coredomain init_30_0 vendor_init_30_0))))))
            (allow init_30_0 tee_file (dir (mounton)))
            (allow priv_app_30_0 tee_file (dir (getattr)))
            (allow init_30_0 vendor_firmware_file (file (mounton)))
            (allow priv_app_30_0 vendor_firmware_file (file (getattr)))
            (allow init_30_0 vendor_npu_firmware_file (file (mounton)))
            (allow priv_app_30_0 vendor_npu_firmware_file (file (getattr)))
            """.trimIndent(),
        ),
        expectedSha256 = "",
    )
}

private fun p3sDeviceConfigsMod(project: File): Mod {
    val siopDefaultXml = File(project, "assets/samsung/dvfs/siop_default.xml").readText()
    val ssrmDefaultXml = File(project, "assets/samsung/dvfs/ssrm_default.xml").readText()
    val siopModelXml = File(project, "assets/samsung/p3s/dvfs/siop_model.xml").readText()
    return p3sAndroid16Mod(
        id = "device-configs",
        title = "Galaxy S21 Ultra device camera, DVFS/SIOP & VINTF configs",
        description = "Installs UN1CA p3s camera-feature.xml, compatibility_matrix.device.xml, and switches SDHMS/SSRM to siop_p3s_exynos2100.xml.",
        assets = mapOf(
            "assets/camera-feature.xml" to "assets/samsung/p3s/camera/camera-feature.xml",
            "assets/compatibility_matrix.device.xml" to "assets/samsung/p3s/vintf/compatibility_matrix.device.xml",
        ),
    ) {
        copy(
            "p3s-camera-feature",
            "assets/camera-feature.xml",
            Partition.SYSTEM,
            "system/cameradata/camera-feature.xml",
            metadata = SYSTEM_XML_METADATA,
        )
        copy(
            "p3s-vintf-matrix",
            "assets/compatibility_matrix.device.xml",
            Partition.SYSTEM,
            "system/etc/vintf/compatibility_matrix.device.xml",
            metadata = SYSTEM_XML_METADATA,
        )
        apkJarPatch(
            "p3s-sdhms-siop",
            Partition.SYSTEM,
            "system/priv-app/SamsungDeviceHealthManagerService/SamsungDeviceHealthManagerService.apk",
        ) {
            addFile("assets/siop_default.xml", siopDefaultXml)
            addFile("assets/ssrm_default.xml", ssrmDefaultXml)
            addFile("assets/siop_p3s_exynos2100.xml", siopModelXml)
            method("Lcom/sec/android/sdhms/settings/M;", "k(Landroid/content/Context;)V") {
                replace(
                    """
                    move-result p1

                    sput-boolean p1, Lcom/sec/android/sdhms/settings/M;->f:Z
                    """.trimIndent(),
                    """
                    const/4 p1, 0x0

                    sput-boolean p1, Lcom/sec/android/sdhms/settings/M;->f:Z
                    """.trimIndent(),
                )
            }
            method("LU1/w;", "<clinit>()V") {
                replace(
                    "const-string v6, \"siop_r9s_exynos2100\"",
                    "const-string v6, \"siop_p3s_exynos2100\"",
                )
            }
        }
        apkJarPatch("p3s-ssrm-siop", Partition.SYSTEM, "system/framework/ssrm.jar") {
            method("Lcom/android/server/ssrm/Feature;", "<clinit>()V") {
                replace(
                    "const-string v0, \"siop_r9s_exynos2100\"",
                    "const-string v0, \"siop_p3s_exynos2100\"",
                )
            }
        }
    }
}
