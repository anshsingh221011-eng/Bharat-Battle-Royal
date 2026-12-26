#pragma once

#include "CoreMinimal.h"
#include "Subsystems/GameInstanceSubsystem.h"
#include "BharatTypes.h"
#include "BharatAudioSubsystem.generated.h"

class USoundBase;
class UAudioComponent;

UCLASS()
class BHARATBATTLEROYALE_API UBharatAudioSubsystem : public UGameInstanceSubsystem
{
    GENERATED_BODY()

public:
    UFUNCTION(BlueprintCallable, Category="Bharat|Audio")
    void ApplyAudioMix(float Master, float Sfx, float Ambient, float Music, bool bMuted);

    UFUNCTION(BlueprintCallable, Category="Bharat|Audio")
    void SwitchDistrictAmbience(EBharatDistrictId DistrictId);

    UFUNCTION(BlueprintCallable, Category="Bharat|Audio")
    void SetInteriorReverbActive(bool bInsideBuilding);

    UFUNCTION(BlueprintPure, Category="Bharat|Audio")
    float GetEffectiveVolume(float ChannelVolume) const;

protected:
    float MasterVolume = 0.85f;
    float SfxVolume = 0.90f;
    float AmbientVolume = 0.65f;
    float MusicVolume = 0.50f;
    bool bIsMuted = false;
    bool bInteriorMuffled = false;
    EBharatDistrictId ActiveDistrict = EBharatDistrictId::TrainingArena;
};
