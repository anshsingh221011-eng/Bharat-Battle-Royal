#include "BharatAtmosphereManager.h"
#include "Components/DirectionalLightComponent.h"
#include "Components/ExponentialHeightFogComponent.h"
#include "Engine/DirectionalLight.h"
#include "Engine/ExponentialHeightFog.h"
#include "NiagaraComponent.h"

ABharatAtmosphereManager::ABharatAtmosphereManager()
{
    PrimaryActorTick.bCanEverTick = true;
}

void ABharatAtmosphereManager::Tick(float DeltaTime)
{
    Super::Tick(DeltaTime);
    if (bAdvanceDayNightCycle)
    {
        TimeOfDayHours = FMath::Fmod(TimeOfDayHours + (CycleSpeedHoursPerMinute / 60.f) * DeltaTime, 24.f);
        ApplyLightingAndWeather();
    }
}

void ABharatAtmosphereManager::SetTimeOfDayHours(float Hour0To24)
{
    TimeOfDayHours = FMath::Fmod(FMath::Max(0.f, Hour0To24), 24.f);
    ApplyLightingAndWeather();
}

void ABharatAtmosphereManager::SetWeatherType(EBharatWeatherType NewWeather)
{
    CurrentWeather = NewWeather;
    ApplyLightingAndWeather();
}

void ABharatAtmosphereManager::ApplyLightingAndWeather()
{
    if (SunLight)
    {
        const float PitchDeg = ((TimeOfDayHours - 6.f) / 12.f) * -180.f;
        SunLight->SetActorRotation(FRotator(PitchDeg, -35.f, 0.f));

        if (UDirectionalLightComponent* LC = Cast<UDirectionalLightComponent>(SunLight->GetLightComponent()))
        {
            const bool bGolden = (TimeOfDayHours >= 5.5f && TimeOfDayHours <= 8.f)
                || (TimeOfDayHours >= 16.f && TimeOfDayHours <= 19.f);
            LC->SetLightColor(bGolden ? FLinearColor(1.f, 0.72f, 0.45f) : FLinearColor(1.f, 0.96f, 0.90f));
            LC->SetIntensity(CurrentWeather == EBharatWeatherType::MonsoonRain ? 3.2f : 8.5f);
        }
    }

    if (HeightFog)
    {
        if (UExponentialHeightFogComponent* FC = HeightFog->GetComponent())
        {
            const float Density = (CurrentWeather == EBharatWeatherType::MorningMist) ? 0.032f
                : (CurrentWeather == EBharatWeatherType::MonsoonRain) ? 0.022f
                : (CurrentWeather == EBharatWeatherType::EveningDusk) ? 0.014f
                : 0.008f;
            FC->SetFogDensity(Density);
        }
    }

    if (RainParticleSystem)
    {
        if (CurrentWeather == EBharatWeatherType::MonsoonRain)
        {
            RainParticleSystem->Activate();
        }
        else
        {
            RainParticleSystem->Deactivate();
        }
    }
}
