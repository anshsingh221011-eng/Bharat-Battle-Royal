#pragma once

#include "CoreMinimal.h"
#include "GameFramework/PlayerState.h"
#include "BharatPlayerState.generated.h"

UCLASS()
class BHARATBATTLEROYALE_API ABharatPlayerState : public APlayerState
{
    GENERATED_BODY()

public:
    virtual void GetLifetimeReplicatedProps(TArray<FLifetimeProperty>& OutLifetimeProps) const override;

    UFUNCTION(BlueprintCallable, Category="Bharat|Profile")
    void SetCallsign(const FString& NewCallsign);

    UFUNCTION(BlueprintPure, Category="Bharat|Profile")
    FString GetCallsign() const { return Callsign; }

    UFUNCTION(BlueprintPure, Category="Bharat|Profile")
    FName GetEquippedOutfit() const { return EquippedOutfitId; }

protected:
    UPROPERTY(Replicated, BlueprintReadOnly, Category="Bharat|Profile")
    FString Callsign = TEXT("YATRI-01");

    UPROPERTY(Replicated, BlueprintReadOnly, Category="Bharat|Profile")
    FName EquippedOutfitId = TEXT("BanarasStrider");
};
