#pragma once

#include "CoreMinimal.h"
#include "GameFramework/SaveGame.h"
#include "BharatTypes.h"
#include "BharatSaveGame.generated.h"

UCLASS()
class BHARATBATTLEROYALE_API UBharatSaveGame : public USaveGame
{
    GENERATED_BODY()

public:
    UPROPERTY(VisibleAnywhere, BlueprintReadWrite, Category="Bharat|Profile")
    FString Callsign = TEXT("YATRI-01");

    UPROPERTY(VisibleAnywhere, BlueprintReadWrite, Category="Bharat|Graphics")
    EBharatGraphicsTier GraphicsTier = EBharatGraphicsTier::Medium;

    UPROPERTY(VisibleAnywhere, BlueprintReadWrite, Category="Bharat|Graphics")
    float ResolutionScale = 0.85f;

    UPROPERTY(VisibleAnywhere, BlueprintReadWrite, Category="Bharat|Graphics")
    int32 TargetFrameRate = 60;

    UPROPERTY(VisibleAnywhere, BlueprintReadWrite, Category="Bharat|Graphics")
    int32 ShadowQuality = 1;

    UPROPERTY(VisibleAnywhere, BlueprintReadWrite, Category="Bharat|Graphics")
    int32 TextureQuality = 1;

    UPROPERTY(VisibleAnywhere, BlueprintReadWrite, Category="Bharat|Graphics")
    int32 EffectsQuality = 1;

    UPROPERTY(VisibleAnywhere, BlueprintReadWrite, Category="Bharat|Graphics")
    int32 ViewDistanceQuality = 1;

    UPROPERTY(VisibleAnywhere, BlueprintReadWrite, Category="Bharat|Graphics")
    bool bDynamicResolution = true;

    UPROPERTY(VisibleAnywhere, BlueprintReadWrite, Category="Bharat|Audio")
    float MasterVolume = 0.85f;

    UPROPERTY(VisibleAnywhere, BlueprintReadWrite, Category="Bharat|Audio")
    float SfxVolume = 0.90f;

    UPROPERTY(VisibleAnywhere, BlueprintReadWrite, Category="Bharat|Audio")
    float AmbientVolume = 0.65f;

    UPROPERTY(VisibleAnywhere, BlueprintReadWrite, Category="Bharat|Audio")
    float MusicVolume = 0.50f;

    UPROPERTY(VisibleAnywhere, BlueprintReadWrite, Category="Bharat|Audio")
    bool bAudioMuted = false;

    UPROPERTY(VisibleAnywhere, BlueprintReadWrite, Category="Bharat|Controls")
    EBharatTouchLayoutPreset TouchLayoutPreset = EBharatTouchLayoutPreset::PhoneCompact;

    UPROPERTY(VisibleAnywhere, BlueprintReadWrite, Category="Bharat|Controls")
    float CameraSensitivity = 1.0f;

    UPROPERTY(VisibleAnywhere, BlueprintReadWrite, Category="Bharat|Controls")
    bool bInvertLookY = false;

    UPROPERTY(VisibleAnywhere, BlueprintReadWrite, Category="Bharat|Controls")
    bool bSprintHoldMode = false;

    UPROPERTY(VisibleAnywhere, BlueprintReadWrite, Category="Bharat|Controls")
    TArray<FBharatControlButtonLayout> CustomButtonLayouts;

    UPROPERTY(VisibleAnywhere, BlueprintReadWrite, Category="Bharat|Localization")
    FString LanguageCode = TEXT("en");

    UPROPERTY(VisibleAnywhere, BlueprintReadWrite, Category="Bharat|Customization")
    FName EquippedOutfitId = TEXT("BanarasStrider");

    UPROPERTY(VisibleAnywhere, BlueprintReadWrite, Category="Bharat|Customization")
    FName EquippedHeadgearId = TEXT("TacticalVisor");

    UPROPERTY(VisibleAnywhere, BlueprintReadWrite, Category="Bharat|Customization")
    FLinearColor AccentColor = FLinearColor(1.f, 0.48f, 0.09f, 1.f);

    UPROPERTY(VisibleAnywhere, BlueprintReadWrite, Category="Bharat|Customization")
    FName FavoriteEmoteId = TEXT("Namaste");

    UPROPERTY(VisibleAnywhere, BlueprintReadWrite, Category="Bharat|World")
    float TimeOfDayHours = 16.8f;

    UPROPERTY(VisibleAnywhere, BlueprintReadWrite, Category="Bharat|World")
    EBharatWeatherType WeatherType = EBharatWeatherType::ClearGolden;

    UPROPERTY(VisibleAnywhere, BlueprintReadWrite, Category="Bharat|World")
    int32 NpcCrowdDensity = 2;

    UPROPERTY(VisibleAnywhere, BlueprintReadWrite, Category="Bharat|Training")
    float PersonalBestSeconds = -1.0f;

    UPROPERTY(VisibleAnywhere, BlueprintReadWrite, Category="Bharat|Training")
    int32 CompletedRuns = 0;

    UPROPERTY(VisibleAnywhere, BlueprintReadWrite, Category="Bharat|Training")
    TMap<FName, float> CoursePersonalBests;

    UPROPERTY(VisibleAnywhere, BlueprintReadWrite, Category="Bharat|Training")
    TArray<EBharatDistrictId> DiscoveredDistricts;
};
