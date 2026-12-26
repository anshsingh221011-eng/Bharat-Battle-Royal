#pragma once

#include "CoreMinimal.h"
#include "GameFramework/Actor.h"
#include "BharatTypes.h"
#include "BharatAtmosphereManager.generated.h"

class ADirectionalLight;
class AExponentialHeightFog;
class UNiagaraComponent;

UCLASS(Blueprintable)
class BHARATBATTLEROYALE_API ABharatAtmosphereManager : public AActor
{
    GENERATED_BODY()

public:
    ABharatAtmosphereManager();

    virtual void Tick(float DeltaTime) override;

    UFUNCTION(BlueprintCallable, Category="Bharat|Atmosphere")
    void SetTimeOfDayHours(float Hour0To24);

    UFUNCTION(BlueprintCallable, Category="Bharat|Atmosphere")
    void SetWeatherType(EBharatWeatherType NewWeather);

    UFUNCTION(BlueprintPure, Category="Bharat|Atmosphere")
    float GetTimeOfDayHours() const { return TimeOfDayHours; }

    UFUNCTION(BlueprintPure, Category="Bharat|Atmosphere")
    EBharatWeatherType GetWeatherType() const { return CurrentWeather; }

protected:
    UPROPERTY(EditAnywhere, BlueprintReadWrite, Category="Bharat|Atmosphere")
    TObjectPtr<ADirectionalLight> SunLight;

    UPROPERTY(EditAnywhere, BlueprintReadWrite, Category="Bharat|Atmosphere")
    TObjectPtr<AExponentialHeightFog> HeightFog;

    UPROPERTY(EditAnywhere, BlueprintReadWrite, Category="Bharat|Atmosphere")
    TObjectPtr<UNiagaraComponent> RainParticleSystem;

    UPROPERTY(EditAnywhere, BlueprintReadWrite, Category="Bharat|Atmosphere")
    float TimeOfDayHours = 16.8f;

    UPROPERTY(EditAnywhere, BlueprintReadWrite, Category="Bharat|Atmosphere")
    bool bAdvanceDayNightCycle = false;

    UPROPERTY(EditAnywhere, BlueprintReadWrite, Category="Bharat|Atmosphere")
    float CycleSpeedHoursPerMinute = 0.25f;

    UPROPERTY(EditAnywhere, BlueprintReadWrite, Category="Bharat|Atmosphere")
    EBharatWeatherType CurrentWeather = EBharatWeatherType::ClearGolden;

    void ApplyLightingAndWeather();
};
