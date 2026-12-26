#include "BharatGameMode.h"
#include "BharatBattleRoyale.h"
#include "BharatCharacter.h"
#include "BharatGameState.h"
#include "BharatPlayerController.h"
#include "BharatPlayerState.h"

ABharatGameMode::ABharatGameMode()
{
    DefaultPawnClass = ABharatCharacter::StaticClass();
    PlayerControllerClass = ABharatPlayerController::StaticClass();
    GameStateClass = ABharatGameState::StaticClass();
    PlayerStateClass = ABharatPlayerState::StaticClass();
}

void ABharatGameMode::PreLogin(const FString& Options, const FString& Address, const FUniqueNetIdRepl& UniqueId, FString& ErrorMessage)
{
    Super::PreLogin(Options, Address, UniqueId, ErrorMessage);
    if (!ErrorMessage.IsEmpty())
    {
        return;
    }
    if (GetNumPlayers() >= MaxConcurrentPlayers)
    {
        ErrorMessage = FString::Printf(TEXT("Server full (%d/%d). Please try again later."), GetNumPlayers(), MaxConcurrentPlayers);
        UE_LOG(LogBharatNet, Warning, TEXT("Rejected connection from %s: server full (%d/%d)."), *Address, GetNumPlayers(), MaxConcurrentPlayers);
    }
}

void ABharatGameMode::PostLogin(APlayerController* NewPlayer)
{
    Super::PostLogin(NewPlayer);
    if (ABharatGameState* GS = GetGameState<ABharatGameState>())
    {
        GS->SetConnectedPlayerCount(GetNumPlayers());
    }
    UE_LOG(LogBharatNet, Log, TEXT("Participant joined (%d/%d)."), GetNumPlayers(), MaxConcurrentPlayers);
}

void ABharatGameMode::Logout(AController* Exiting)
{
    Super::Logout(Exiting);
    // Super::Logout already removes Exiting from the world player count in UE 5.x.
    const int32 Remaining = FMath::Max(0, GetNumPlayers());
    if (ABharatGameState* GS = GetGameState<ABharatGameState>())
    {
        GS->SetConnectedPlayerCount(Remaining);
    }
    UE_LOG(LogBharatNet, Log, TEXT("Participant left (%d/%d remaining)."), Remaining, MaxConcurrentPlayers);
}

void ABharatGameMode::SetMatchPhase(EBharatMatchPhase NewPhase)
{
    if (ABharatGameState* GS = GetGameState<ABharatGameState>())
    {
        GS->SetMatchPhase(NewPhase);
    }
}
