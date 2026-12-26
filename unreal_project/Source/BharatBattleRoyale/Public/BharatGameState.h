#pragma once

#include "CoreMinimal.h"
#include "GameFramework/GameStateBase.h"
#include "BharatTypes.h"
#include "BharatGameState.generated.h"

UCLASS()
class BHARATBATTLEROYALE_API ABharatGameState : public AGameStateBase
{
    GENERATED_BODY()

public:
    virtual void GetLifetimeReplicatedProps(TArray<FLifetimeProperty>& OutLifetimeProps) const override;

    UFUNCTION(BlueprintPure, Category="Bharat|Match")
    EBharatMatchPhase GetMatchPhase() const { return MatchPhase; }

    UFUNCTION(BlueprintPure, Category="Bharat|Match")
    int32 GetConnectedPlayerCount() const { return ConnectedPlayerCount; }

    void SetMatchPhase(EBharatMatchPhase NewPhase);
    void SetConnectedPlayerCount(int32 Count);

protected:
    UPROPERTY(Replicated, BlueprintReadOnly, Category="Bharat|Match")
    EBharatMatchPhase MatchPhase = EBharatMatchPhase::FreeExploration;

    UPROPERTY(Replicated, BlueprintReadOnly, Category="Bharat|Match")
    int32 ConnectedPlayerCount = 0;
};
