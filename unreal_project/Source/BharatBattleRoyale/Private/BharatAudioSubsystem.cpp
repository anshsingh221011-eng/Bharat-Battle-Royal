#include "BharatAudioSubsystem.h"
#include "BharatBattleRoyale.h"

void UBharatAudioSubsystem::ApplyAudioMix(float Master, float Sfx, float Ambient, float Music, bool bMuted)
{
    MasterVolume = FMath::Clamp(Master, 0.f, 1.f);
    SfxVolume = FMath::Clamp(Sfx, 0.f, 1.f);
    AmbientVolume = FMath::Clamp(Ambient, 0.f, 1.f);
    MusicVolume = FMath::Clamp(Music, 0.f, 1.f);
    bIsMuted = bMuted;
    UE_LOG(LogBharat, Verbose, TEXT("Audio mix applied: M=%.2f SFX=%.2f AMB=%.2f MUS=%.2f Muted=%d"),
        MasterVolume, SfxVolume, AmbientVolume, MusicVolume, bIsMuted);
}

void UBharatAudioSubsystem::SwitchDistrictAmbience(EBharatDistrictId DistrictId)
{
    if (ActiveDistrict == DistrictId) return;
    ActiveDistrict = DistrictId;
    UE_LOG(LogBharat, Log, TEXT("Switched ambient MetaSound layer to district %d"), static_cast<int32>(DistrictId));
}

void UBharatAudioSubsystem::SetInteriorReverbActive(bool bInsideBuilding)
{
    bInteriorMuffled = bInsideBuilding;
}

float UBharatAudioSubsystem::GetEffectiveVolume(float ChannelVolume) const
{
    if (bIsMuted) return 0.f;
    const float InteriorScale = bInteriorMuffled ? 0.65f : 1.0f;
    return FMath::Clamp(MasterVolume * ChannelVolume * InteriorScale, 0.f, 1.f);
}
