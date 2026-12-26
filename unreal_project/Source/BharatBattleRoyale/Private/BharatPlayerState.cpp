#include "BharatPlayerState.h"
#include "Net/UnrealNetwork.h"

void ABharatPlayerState::SetCallsign(const FString& NewCallsign)
{
    if (HasAuthority())
    {
        Callsign = NewCallsign.Left(16);
    }
}

void ABharatPlayerState::GetLifetimeReplicatedProps(TArray<FLifetimeProperty>& OutLifetimeProps) const
{
    Super::GetLifetimeReplicatedProps(OutLifetimeProps);
    DOREPLIFETIME(ABharatPlayerState, Callsign);
    DOREPLIFETIME(ABharatPlayerState, EquippedOutfitId);
}
