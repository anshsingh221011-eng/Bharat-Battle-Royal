#include "BharatGameState.h"
#include "Net/UnrealNetwork.h"

void ABharatGameState::SetMatchPhase(EBharatMatchPhase NewPhase)
{
    if (HasAuthority())
    {
        MatchPhase = NewPhase;
    }
}

void ABharatGameState::SetConnectedPlayerCount(int32 Count)
{
    if (HasAuthority())
    {
        ConnectedPlayerCount = Count;
    }
}

void ABharatGameState::GetLifetimeReplicatedProps(TArray<FLifetimeProperty>& OutLifetimeProps) const
{
    Super::GetLifetimeReplicatedProps(OutLifetimeProps);
    DOREPLIFETIME(ABharatGameState, MatchPhase);
    DOREPLIFETIME(ABharatGameState, ConnectedPlayerCount);
}
