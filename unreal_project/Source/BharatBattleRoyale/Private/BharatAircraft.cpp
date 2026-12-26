#include "BharatAircraft.h"
#include "BharatBattleRoyale.h"
#include "BharatCharacter.h"
#include "Components/SceneComponent.h"
#include "Components/StaticMeshComponent.h"
#include "Net/UnrealNetwork.h"

ABharatAircraftCarrier::ABharatAircraftCarrier()
{
    PrimaryActorTick.bCanEverTick = true;
    bReplicates = true;
    SetReplicateMovement(true);

    SceneRoot = CreateDefaultSubobject<USceneComponent>(TEXT("SceneRoot"));
    RootComponent = SceneRoot;

    FuselageMesh = CreateDefaultSubobject<UStaticMeshComponent>(TEXT("FuselageMesh"));
    FuselageMesh->SetupAttachment(SceneRoot);
    FuselageMesh->SetCollisionProfileName(TEXT("NoCollision"));
}

void ABharatAircraftCarrier::StartFlightCorridor(const FVector& InStartLocation, const FVector& InEndLocation, float DurationSeconds)
{
    StartLocation = InStartLocation;
    EndLocation = InEndLocation;
    FlightDurationSeconds = FMath::Max(5.f, DurationSeconds);
    FlightProgress = 0.f;
    bFlightActive = true;
    bBroadcastedDropWindow = false;

    const FVector Dir = (EndLocation - StartLocation).GetSafeNormal();
    SetActorLocationAndRotation(StartLocation, Dir.IsNearlyZero() ? FRotator::ZeroRotator : Dir.Rotation(), false, nullptr, ETeleportType::TeleportPhysics);
    OnFlightStarted.Broadcast();
    UE_LOG(LogBharat, Log, TEXT("Aircraft corridor started: %s -> %s (%.1fs)"),
        *StartLocation.ToString(), *EndLocation.ToString(), FlightDurationSeconds);
}

bool ABharatAircraftCarrier::BoardPassenger(ABharatCharacter* Character)
{
    if (!Character)
    {
        return false;
    }
    if (!BoardedPassengers.Contains(Character))
    {
        BoardedPassengers.Add(Character);
    }
    Character->EnterAerialEntry(GetActorLocation() + FVector(0.f, 0.f, ExitDropClearanceZ));
    return true;
}

bool ABharatAircraftCarrier::RequestPlayerDrop(ABharatCharacter* Character)
{
    if (!Character || !IsDropWindowOpen())
    {
        return false;
    }
    const int32 Removed = BoardedPassengers.RemoveAll([Character](const TWeakObjectPtr<ABharatCharacter>& Entry)
    {
        return !Entry.IsValid() || Entry.Get() == Character;
    });
    if (Removed == 0 && !Character->IsInAircraftEntry())
    {
        return false;
    }

    const FVector SafeDropLoc = GetActorLocation() + FVector(0.f, 0.f, ExitDropClearanceZ);
    Character->SetActorLocation(SafeDropLoc, false, nullptr, ETeleportType::TeleportPhysics);
    Character->ExitAircraftAndSkydive();
    return true;
}

void ABharatAircraftCarrier::ForceDropAllPassengers()
{
    const FVector SafeDropLoc = GetActorLocation() + FVector(0.f, 0.f, ExitDropClearanceZ);
    for (const TWeakObjectPtr<ABharatCharacter>& Entry : BoardedPassengers)
    {
        if (ABharatCharacter* Char = Entry.Get())
        {
            Char->SetActorLocation(SafeDropLoc, false, nullptr, ETeleportType::TeleportPhysics);
            Char->ExitAircraftAndSkydive();
        }
    }
    BoardedPassengers.Empty();
}

void ABharatAircraftCarrier::Tick(float DeltaTime)
{
    Super::Tick(DeltaTime);
    if (!bFlightActive)
    {
        return;
    }

    FlightProgress = FMath::Clamp(FlightProgress + (DeltaTime / FMath::Max(1.f, FlightDurationSeconds)), 0.f, 1.f);
    const FVector NewPos = FMath::Lerp(StartLocation, EndLocation, FlightProgress);
    const FVector Dir = (EndLocation - StartLocation).GetSafeNormal();
    SetActorLocationAndRotation(NewPos, Dir.IsNearlyZero() ? GetActorRotation() : Dir.Rotation());

    for (int32 i = BoardedPassengers.Num() - 1; i >= 0; --i)
    {
        if (ABharatCharacter* Char = BoardedPassengers[i].Get())
        {
            Char->SetActorLocation(NewPos + FVector(0.f, 0.f, ExitDropClearanceZ), false, nullptr, ETeleportType::TeleportPhysics);
        }
        else
        {
            BoardedPassengers.RemoveAtSwap(i);
        }
    }

    if (!bBroadcastedDropWindow && FlightProgress >= DropWindowStart)
    {
        bBroadcastedDropWindow = true;
        OnDropWindowOpened.Broadcast();
    }

    if (FlightProgress >= DropWindowEnd && BoardedPassengers.Num() > 0)
    {
        ForceDropAllPassengers();
    }

    if (FlightProgress >= 1.f)
    {
        bFlightActive = false;
        ForceDropAllPassengers();
        OnFlightCompleted.Broadcast();
    }
}

void ABharatAircraftCarrier::GetLifetimeReplicatedProps(TArray<FLifetimeProperty>& OutLifetimeProps) const
{
    Super::GetLifetimeReplicatedProps(OutLifetimeProps);
    DOREPLIFETIME(ABharatAircraftCarrier, StartLocation);
    DOREPLIFETIME(ABharatAircraftCarrier, EndLocation);
    DOREPLIFETIME(ABharatAircraftCarrier, FlightDurationSeconds);
    DOREPLIFETIME(ABharatAircraftCarrier, FlightProgress);
    DOREPLIFETIME(ABharatAircraftCarrier, bFlightActive);
}
