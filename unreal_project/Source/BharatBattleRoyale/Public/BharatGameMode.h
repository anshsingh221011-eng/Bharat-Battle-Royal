#pragma once

#include "CoreMinimal.h"
#include "GameFramework/GameModeBase.h"
#include "BharatTypes.h"
#include "BharatGameMode.generated.h"

UCLASS()
class BHARATBATTLEROYALE_API ABharatGameMode : public AGameModeBase
{
    GENERATED_BODY()

public:
    ABharatGameMode();

    virtual void PreLogin(const FString& Options, const FString& Address, const FUniqueNetIdRepl& UniqueId, FString& ErrorMessage) override;
    virtual void PostLogin(APlayerController* NewPlayer) override;
    virtual void Logout(AController* Exiting) override;

    UFUNCTION(BlueprintCallable, Category="Bharat|Match")
    void SetMatchPhase(EBharatMatchPhase NewPhase);

    UFUNCTION(BlueprintPure, Category="Bharat|Match")
    int32 GetMaxConcurrentParticipants() const { return MaxConcurrentPlayers; }

protected:
    UPROPERTY(EditDefaultsOnly, Category="Bharat|Match")
    int32 MaxConcurrentPlayers = 50;
};
