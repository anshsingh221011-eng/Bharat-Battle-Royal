#pragma once

#include "CoreMinimal.h"
#include "Engine/GameInstance.h"
#include "BharatTypes.h"
#include "BharatGameInstance.generated.h"

class UBharatSaveGame;

UCLASS()
class BHARATBATTLEROYALE_API UBharatGameInstance : public UGameInstance
{
    GENERATED_BODY()

public:
    virtual void Init() override;

    UFUNCTION(BlueprintCallable, Category="Bharat|Save")
    void LoadOrCreateSave();

    UFUNCTION(BlueprintCallable, Category="Bharat|Save")
    bool PersistSave();

    UFUNCTION(BlueprintPure, Category="Bharat|Save")
    UBharatSaveGame* GetSaveData() const { return CachedSaveGame; }

    UFUNCTION(BlueprintCallable, Category="Bharat|Navigation")
    void TravelToMapWithLoading(FName MapPackageName, EBharatDistrictId TargetDistrict);

    UFUNCTION(BlueprintPure, Category="Bharat|Navigation")
    EBharatDistrictId GetPendingDistrict() const { return PendingDistrict; }

    UFUNCTION(BlueprintPure, Category="Bharat|Save")
    static FString GetSaveSlotName() { return TEXT("BharatLocalSaveV1"); }

protected:
    UPROPERTY()
    TObjectPtr<UBharatSaveGame> CachedSaveGame;

    UPROPERTY(BlueprintReadOnly, Category="Bharat|Navigation")
    EBharatDistrictId PendingDistrict = EBharatDistrictId::TrainingArena;
};
