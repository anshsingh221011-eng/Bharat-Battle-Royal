#pragma once

#include "CoreMinimal.h"
#include "GameFramework/Actor.h"
#include "BharatAircraft.generated.h"

class USceneComponent;
class UStaticMeshComponent;
class ABharatCharacter;

DECLARE_DYNAMIC_MULTICAST_DELEGATE(FOnBharatFlightStarted);
DECLARE_DYNAMIC_MULTICAST_DELEGATE(FOnBharatDropWindowOpened);
DECLARE_DYNAMIC_MULTICAST_DELEGATE(FOnBharatFlightCompleted);

/**
 * Server-authoritative cinematic aerial arrival carrier moving along a straight
 * high-altitude corridor. Manages safe passenger boarding, drop-window validation,
 * exit clearance offset, and forced drop at the end of the corridor.
 */
UCLASS(Blueprintable)
class BHARATBATTLEROYALE_API ABharatAircraftCarrier : public AActor
{
    GENERATED_BODY()

public:
    ABharatAircraftCarrier();

    virtual void Tick(float DeltaTime) override;
    virtual void GetLifetimeReplicatedProps(TArray<FLifetimeProperty>& OutLifetimeProps) const override;

    UFUNCTION(BlueprintCallable, Category="Bharat|Aerial")
    void StartFlightCorridor(const FVector& InStartLocation, const FVector& InEndLocation, float DurationSeconds);

    UFUNCTION(BlueprintCallable, Category="Bharat|Aerial")
    bool BoardPassenger(ABharatCharacter* Character);

    UFUNCTION(BlueprintCallable, Category="Bharat|Aerial")
    bool RequestPlayerDrop(ABharatCharacter* Character);

    UFUNCTION(BlueprintCallable, Category="Bharat|Aerial")
    void ForceDropAllPassengers();

    UFUNCTION(BlueprintPure, Category="Bharat|Aerial")
    bool IsFlightActive() const { return bFlightActive; }

    UFUNCTION(BlueprintPure, Category="Bharat|Aerial")
    bool IsDropWindowOpen() const { return bFlightActive && FlightProgress >= DropWindowStart && FlightProgress <= DropWindowEnd; }

    UFUNCTION(BlueprintPure, Category="Bharat|Aerial")
    float GetFlightProgress() const { return FlightProgress; }

    UFUNCTION(BlueprintPure, Category="Bharat|Aerial")
    int32 GetPassengerCount() const { return BoardedPassengers.Num(); }

    UPROPERTY(EditAnywhere, BlueprintReadWrite, Category="Bharat|Aerial")
    float DropWindowStart = 0.15f;

    UPROPERTY(EditAnywhere, BlueprintReadWrite, Category="Bharat|Aerial")
    float DropWindowEnd = 0.92f;

    UPROPERTY(EditAnywhere, BlueprintReadWrite, Category="Bharat|Aerial")
    float ExitDropClearanceZ = -260.f;

    UPROPERTY(BlueprintAssignable, Category="Bharat|Aerial")
    FOnBharatFlightStarted OnFlightStarted;

    UPROPERTY(BlueprintAssignable, Category="Bharat|Aerial")
    FOnBharatDropWindowOpened OnDropWindowOpened;

    UPROPERTY(BlueprintAssignable, Category="Bharat|Aerial")
    FOnBharatFlightCompleted OnFlightCompleted;

protected:
    UPROPERTY(VisibleAnywhere, BlueprintReadOnly, Category="Components")
    TObjectPtr<USceneComponent> SceneRoot;

    UPROPERTY(VisibleAnywhere, BlueprintReadOnly, Category="Components")
    TObjectPtr<UStaticMeshComponent> FuselageMesh;

    UPROPERTY(Replicated, BlueprintReadOnly, Category="Bharat|Aerial")
    FVector StartLocation = FVector(-96000.f, -72000.f, 38000.f);

    UPROPERTY(Replicated, BlueprintReadOnly, Category="Bharat|Aerial")
    FVector EndLocation = FVector(86000.f, 76000.f, 38000.f);

    UPROPERTY(Replicated, BlueprintReadOnly, Category="Bharat|Aerial")
    float FlightDurationSeconds = 55.f;

    UPROPERTY(Replicated, BlueprintReadOnly, Category="Bharat|Aerial")
    float FlightProgress = 0.f;

    UPROPERTY(Replicated, BlueprintReadOnly, Category="Bharat|Aerial")
    bool bFlightActive = false;

private:
    TArray<TWeakObjectPtr<ABharatCharacter>> BoardedPassengers;
    bool bBroadcastedDropWindow = false;
};
