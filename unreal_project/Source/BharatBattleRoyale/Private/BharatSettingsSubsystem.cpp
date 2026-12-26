#include "BharatSettingsSubsystem.h"
#include "BharatAudioSubsystem.h"
#include "BharatBattleRoyale.h"
#include "BharatSaveGame.h"
#include "Engine/Engine.h"
#include "GameFramework/GameUserSettings.h"
#include "HAL/PlatformMemory.h"

namespace
{
    int32 SnapToSupportedFpsCap(int32 RequestedFps)
    {
        if (RequestedFps >= 105) return 120;
        if (RequestedFps >= 75) return 90;
        if (RequestedFps >= 45) return 60;
        return 30;
    }
}

EBharatGraphicsTier UBharatSettingsSubsystem::AutoDetectRecommendedProfile()
{
    const FPlatformMemoryConstants MemConstants = FPlatformMemory::GetConstants();
    DetectedRamMb = static_cast<int32>(MemConstants.TotalPhysical / (1024ULL * 1024ULL));

#if PLATFORM_ANDROID
    if (DetectedRamMb >= 10500)
    {
        DetectedTier = EBharatGraphicsTier::High; // 12GB Android High
    }
    else if (DetectedRamMb >= 7000)
    {
        DetectedTier = EBharatGraphicsTier::Medium; // 8GB Android Medium
    }
    else
    {
        DetectedTier = EBharatGraphicsTier::Low; // 6GB Android Low
    }
#else
    DetectedTier = (DetectedRamMb >= 15000) ? EBharatGraphicsTier::Ultra : EBharatGraphicsTier::High;
#endif

    UE_LOG(LogBharat, Log, TEXT("Detected system RAM: %d MB -> Recommended Tier=%d"),
        DetectedRamMb, static_cast<int32>(DetectedTier));
    return DetectedTier;
}

void UBharatSettingsSubsystem::ApplyGraphicsTier(EBharatGraphicsTier Tier, UBharatSaveGame* SaveGame)
{
    UGameUserSettings* GUS = GEngine ? GEngine->GetGameUserSettings() : nullptr;
    const int32 Level = static_cast<int32>(Tier);

    int32 FpsCap = 60;
    float ResScale = 0.85f;
    bool bDynRes = true;

    switch (Tier)
    {
    case EBharatGraphicsTier::Low:
        FpsCap = 30; ResScale = 0.70f; bDynRes = true; break;
    case EBharatGraphicsTier::Medium:
        FpsCap = 60; ResScale = 0.85f; bDynRes = true; break;
    case EBharatGraphicsTier::High:
        FpsCap = 90; ResScale = 0.95f;
#if PLATFORM_ANDROID
        bDynRes = true; // Keep dynamic resolution enabled on Android High for thermals.
#else
        bDynRes = false;
#endif
        break;
    case EBharatGraphicsTier::Ultra:
        FpsCap = 120; ResScale = 1.00f; bDynRes = false; break;
    }

    if (GUS)
    {
        GUS->SetViewDistanceQuality(Level);
        GUS->SetShadowQuality(Level);
        GUS->SetTextureQuality(Level);
        GUS->SetVisualEffectQuality(Level);
        GUS->SetPostProcessingQuality(Level);
        GUS->SetGlobalIlluminationQuality(Level);
        GUS->SetFoliageQuality(Level);
        GUS->SetResolutionScaleNormalized(ResScale);
        GUS->SetDynamicResolutionEnabled(bDynRes);
        GUS->SetFrameRateLimit(static_cast<float>(FpsCap));
        GUS->ApplySettings(false);
    }

    if (SaveGame)
    {
        SaveGame->GraphicsTier = Tier;
        SaveGame->ViewDistanceQuality = Level;
        SaveGame->ShadowQuality = Level;
        SaveGame->TextureQuality = Level;
        SaveGame->EffectsQuality = Level;
        SaveGame->ResolutionScale = ResScale;
        SaveGame->bDynamicResolution = bDynRes;
        SaveGame->TargetFrameRate = FpsCap;
    }
}

void UBharatSettingsSubsystem::ApplySavedSettings(UBharatSaveGame* SaveGame)
{
    if (!SaveGame) return;

    const int32 SnappedFps = SnapToSupportedFpsCap(SaveGame->TargetFrameRate);
    SaveGame->TargetFrameRate = SnappedFps;

    if (UGameUserSettings* GUS = GEngine ? GEngine->GetGameUserSettings() : nullptr)
    {
        GUS->SetViewDistanceQuality(SaveGame->ViewDistanceQuality);
        GUS->SetShadowQuality(SaveGame->ShadowQuality);
        GUS->SetTextureQuality(SaveGame->TextureQuality);
        GUS->SetVisualEffectQuality(SaveGame->EffectsQuality);
        GUS->SetGlobalIlluminationQuality(SaveGame->ViewDistanceQuality);
        GUS->SetFoliageQuality(SaveGame->ViewDistanceQuality);
        GUS->SetResolutionScaleNormalized(FMath::Clamp(SaveGame->ResolutionScale, 0.55f, 1.0f));
        GUS->SetDynamicResolutionEnabled(SaveGame->bDynamicResolution);
        GUS->SetFrameRateLimit(static_cast<float>(SnappedFps));
        GUS->ApplySettings(false);
    }

    if (UGameInstance* GI = GetGameInstance())
    {
        if (UBharatAudioSubsystem* Audio = GI->GetSubsystem<UBharatAudioSubsystem>())
        {
            Audio->ApplyAudioMix(SaveGame->MasterVolume, SaveGame->SfxVolume,
                SaveGame->AmbientVolume, SaveGame->MusicVolume, SaveGame->bAudioMuted);
        }
    }
}

void UBharatSettingsSubsystem::ApplyFrameRateLimit(int32 FpsCap)
{
    const int32 Snapped = SnapToSupportedFpsCap(FpsCap);
    if (UGameUserSettings* GUS = GEngine ? GEngine->GetGameUserSettings() : nullptr)
    {
        GUS->SetFrameRateLimit(static_cast<float>(Snapped));
        GUS->ApplySettings(false);
    }
}
