#pragma once

#include "CoreMinimal.h"
#include "Subsystems/GameInstanceSubsystem.h"
#include "BharatTypes.h"
#include "BharatSettingsSubsystem.generated.h"

class UBharatSaveGame;

UCLASS()
class BHARATBATTLEROYALE_API UBharatSettingsSubsystem : public UGameInstanceSubsystem
{
    GENERATED_BODY()

public:
    UFUNCTION(BlueprintCallable, Category="Bharat|Settings")
    EBharatGraphicsTier AutoDetectRecommendedProfile();

    UFUNCTION(BlueprintCallable, Category="Bharat|Settings")
    void ApplyGraphicsTier(EBharatGraphicsTier Tier, UBharatSaveGame* SaveGame);

    UFUNCTION(BlueprintCallable, Category="Bharat|Settings")
    void ApplySavedSettings(UBharatSaveGame* SaveGame);

    UFUNCTION(BlueprintCallable, Category="Bharat|Settings")
    void ApplyFrameRateLimit(int32 FpsCap);

    UFUNCTION(BlueprintPure, Category="Bharat|Settings")
    EBharatGraphicsTier GetDetectedTier() const { return DetectedTier; }

    UFUNCTION(BlueprintPure, Category="Bharat|Settings")
    int32 GetDetectedSystemRamMb() const { return DetectedRamMb; }

protected:
    EBharatGraphicsTier DetectedTier = EBharatGraphicsTier::Medium;
    int32 DetectedRamMb = 8192;
};
