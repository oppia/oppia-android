package org.oppia.android.domain.platformparameter

import org.oppia.android.app.model.SupportedFeatureFlags
import org.oppia.android.app.model.SupportedPlatformParameters
import org.oppia.android.util.caching.AssetRepository
import javax.inject.Inject

/** Production implementation of [PlatformParameterConfigRetriever]. */
class PlatformParameterConfigRetrieverProdImpl @Inject constructor(
  private val assetRepository: AssetRepository
) : PlatformParameterConfigRetriever {
  override fun loadSupportedPlatformParameters(): SupportedPlatformParameters {
    return assetRepository.tryLoadProtoFromLocalAssets(
      "platform_parameters", SupportedPlatformParameters.getDefaultInstance()
    )
  }

  override fun loadSupportedFeatureFlags(): SupportedFeatureFlags {
    val featureFlagOverrides = assetRepository.tryLoadProtoFromLocalAssets(
      "feature_flags_overrides", SupportedFeatureFlags.getDefaultInstance()
    )
    val baseFeatureFlags = assetRepository.tryLoadProtoFromLocalAssets(
      "feature_flags", SupportedFeatureFlags.getDefaultInstance()
    )
    return applyFeatureFlagOverrides(baseFeatureFlags, featureFlagOverrides)
  }

  companion object {
    /**
     * Returns the feature flags in [baseFlags] with [overrides] applied, keeping exactly one
     * definition for each flag.
     *
     * Each override updates the base definition with the same ID, keeps that definition's place in
     * the list, and keeps any base fields that the override does not set (such as the remote server
     * name, which override files do not include). Overrides for flags that are not in [baseFlags]
     * are added after all of the base definitions.
     */
    fun applyFeatureFlagOverrides(
      baseFlags: SupportedFeatureFlags,
      overrides: SupportedFeatureFlags
    ): SupportedFeatureFlags {
      val overridesById = overrides.featureFlagDefinitionList.associateBy { it.id }
      val baseFlagIds = baseFlags.featureFlagDefinitionList.map { it.id }.toSet()
      val updatedBaseFlags = baseFlags.featureFlagDefinitionList.map { baseFlag ->
        overridesById[baseFlag.id]?.let { override ->
          // mergeFrom() keeps the base value of any field that the override does not set. Since
          // proto3 treats a false boolean as not set, the enabled state is always copied directly
          // so that an override can also turn off a flag that is enabled by default.
          baseFlag.toBuilder()
            .mergeFrom(override)
            .setDefaultIsEnabled(override.defaultIsEnabled)
            .build()
        } ?: baseFlag
      }
      val newFlags = overridesById.values.filter { it.id !in baseFlagIds }
      return SupportedFeatureFlags.newBuilder()
        .addAllFeatureFlagDefinition(updatedBaseFlags + newFlags)
        .build()
    }
  }
}
