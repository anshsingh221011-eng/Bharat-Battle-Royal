#pragma once

#include "CoreMinimal.h"
#include "Engine/DataAsset.h"
#include "BharatTypes.h"
#include "BharatDataAssets.generated.h"

/**
 * Native Unreal replacement for Unity ScriptableObjects — defines a world district's
 * metadata, weather/ambience defaults, NPC density multiplier, and aerial drop anchor.
 */
UCLASS(BlueprintType)
class BHARATBATTLEROYALE_API UBharatDistrictDataAsset : public UPrimaryDataAsset
{
    GENERATED_BODY()

public:
    UPROPERTY(EditDefaultsOnly, BlueprintReadOnly, Category="District")
    EBharatDistrictId DistrictId = EBharatDistrictId::OldCity;

    UPROPERTY(EditDefaultsOnly, BlueprintReadOnly, Category="District")
    FText DisplayName;

    UPROPERTY(EditDefaultsOnly, BlueprintReadOnly, Category="District")
    FText Description;

    UPROPERTY(EditDefaultsOnly, BlueprintReadOnly, Category="District")
    FVector WorldCenter = FVector::ZeroVector;

    UPROPERTY(EditDefaultsOnly, BlueprintReadOnly, Category="District")
    float RadiusCm = 25000.f;

    UPROPERTY(EditDefaultsOnly, BlueprintReadOnly, Category="District")
    EBharatWeatherType DefaultWeather = EBharatWeatherType::ClearGolden;

    UPROPERTY(EditDefaultsOnly, BlueprintReadOnly, Category="District")
    float NpcDensityMultiplier = 1.0f;

    UPROPERTY(EditDefaultsOnly, BlueprintReadOnly, Category="District")
    FName AmbientSoundCueName;

    UPROPERTY(EditDefaultsOnly, BlueprintReadOnly, Category="District")
    FLinearColor AccentColor = FLinearColor(1.f, 0.48f, 0.09f, 1.f);

    virtual FPrimaryAssetId GetPrimaryAssetId() const override
    {
        return FPrimaryAssetId(TEXT("BharatDistrict"), GetFName());
    }
};

/**
 * Native Unreal replacement for Unity ScriptableObjects — centralizes character
 * locomotion, camera probe, aerial descent, and safety constants.
 */
UCLASS(BlueprintType)
class BHARATBATTLEROYALE_API UBharatCharacterConfigDataAsset : public UPrimaryDataAsset
{
    GENERATED_BODY()

public:
    UPROPERTY(EditDefaultsOnly, BlueprintReadOnly, Category="Movement")
    float WalkSpeed = 360.f;

    UPROPERTY(EditDefaultsOnly, BlueprintReadOnly, Category="Movement")
    float RunSpeed = 600.f;

    UPROPERTY(EditDefaultsOnly, BlueprintReadOnly, Category="Movement")
    float SprintSpeed = 890.f;

    UPROPERTY(EditDefaultsOnly, BlueprintReadOnly, Category="Movement")
    float CrouchSpeed = 270.f;

    UPROPERTY(EditDefaultsOnly, BlueprintReadOnly, Category="Movement")
    float SlideSpeed = 820.f;

    UPROPERTY(EditDefaultsOnly, BlueprintReadOnly, Category="Movement")
    float SlideDuration = 0.65f;

    UPROPERTY(EditDefaultsOnly, BlueprintReadOnly, Category="Movement")
    float VaultTraceDistance = 155.f;

    UPROPERTY(EditDefaultsOnly, BlueprintReadOnly, Category="Movement")
    float ClimbMaxHeightCm = 320.f;

    UPROPERTY(EditDefaultsOnly, BlueprintReadOnly, Category="Aerial")
    float SkydiveMaxFallSpeed = 3600.f;

    UPROPERTY(EditDefaultsOnly, BlueprintReadOnly, Category="Aerial")
    float ParachuteMaxFallSpeed = 520.f;

    UPROPERTY(EditDefaultsOnly, BlueprintReadOnly, Category="Aerial")
    float AutoParachuteAltitudeCm = 14000.f;

    UPROPERTY(EditDefaultsOnly, BlueprintReadOnly, Category="Camera")
    float CameraProbeSize = 18.f;

    UPROPERTY(EditDefaultsOnly, BlueprintReadOnly, Category="Safety")
    float WorldMinSafeZ = -4000.f;

    virtual FPrimaryAssetId GetPrimaryAssetId() const override
    {
        return FPrimaryAssetId(TEXT("BharatCharacterConfig"), GetFName());
    }
};

/**
 * Native Unreal replacement for Unity ScriptableObjects — defines a cosmetic item.
 */
UCLASS(BlueprintType)
class BHARATBATTLEROYALE_API UBharatCosmeticDataAsset : public UPrimaryDataAsset
{
    GENERATED_BODY()

public:
    UPROPERTY(EditDefaultsOnly, BlueprintReadOnly, Category="Cosmetic")
    FName CosmeticId;

    UPROPERTY(EditDefaultsOnly, BlueprintReadOnly, Category="Cosmetic")
    FText DisplayName;

    UPROPERTY(EditDefaultsOnly, BlueprintReadOnly, Category="Cosmetic")
    FName SlotType = TEXT("Outfit");

    UPROPERTY(EditDefaultsOnly, BlueprintReadOnly, Category="Cosmetic")
    FLinearColor PrimaryTint = FLinearColor::White;

    UPROPERTY(EditDefaultsOnly, BlueprintReadOnly, Category="Cosmetic")
    FLinearColor AccentTint = FLinearColor(1.f, 0.48f, 0.09f, 1.f);

    UPROPERTY(EditDefaultsOnly, BlueprintReadOnly, Category="Cosmetic")
    FSoftObjectPath MeshAssetPath;

    virtual FPrimaryAssetId GetPrimaryAssetId() const override
    {
        return FPrimaryAssetId(TEXT("BharatCosmetic"), GetFName());
    }
};
