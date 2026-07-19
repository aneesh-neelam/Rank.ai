package me.aneeshneelam.platform.rank.ai.immich;

import com.fasterxml.jackson.annotation.JsonEnumDefaultValue;

public enum ImmichAssetType {
	IMAGE,
	VIDEO,
	AUDIO,
	@JsonEnumDefaultValue
	OTHER
}
