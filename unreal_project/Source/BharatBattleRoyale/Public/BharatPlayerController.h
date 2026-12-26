#pragma once

#include "CoreMinimal.h"
#include "GameFramework/PlayerController.h"
#include "BharatTypes.h"
#include "BharatPlayerController.generated.h"

class UInputAction;
class UInputMappingContext;
class UBharatUIRootWidget;

UCLASS()
class BHARATBATTLEROYALE_API ABharatPlayerController : public APlayerController
{
    GENERATED_BODY()

public:
    virtual void BeginPlay() override;
    virtual void SetupInputComponent() override;
    virtual void OnPossess(APawn* InPawn) override;
    virtual void AcknowledgePossession(APawn* P) override;

    UFUNCTION(BlueprintCallable, Category="Bharat|UI")
    void TogglePauseMenu();

    UFUNCTION(BlueprintCallable, Category="Bharat|UI")
    void NavigateToScreen(EBharatScreenId ScreenId);

    UFUNCTION(BlueprintCallable, Category="Bharat|Preferences")
    void ApplySavedPreferencesToPawn(APawn* TargetPawn);

    UFUNCTION(BlueprintPure, Category="Bharat|Input")
    bool IsUsingTouchControls() const { return bIsTouchDevice; }

    UFUNCTION(BlueprintPure, Category="Bharat|UI")
    bool IsGamePaused() const { return bGamePaused; }

protected:
    UPROPERTY(EditDefaultsOnly, Category="Bharat|Input")
    TObjectPtr<UInputMappingContext> DefaultMappingContext;

    UPROPERTY(EditDefaultsOnly, Category="Bharat|Input")
    TObjectPtr<UInputAction> IA_Pause;

    UPROPERTY(EditDefaultsOnly, Category="Bharat|UI")
    TSubclassOf<UBharatUIRootWidget> UIRootWidgetClass;

    UPROPERTY(BlueprintReadOnly, Category="Bharat|UI")
    TObjectPtr<UBharatUIRootWidget> ActiveUIRoot;

    EBharatScreenId PrePauseScreen = EBharatScreenId::Training;
    bool bGamePaused = false;
    bool bIsTouchDevice = false;

private:
    void ApplyInputModeForPauseState(bool bPaused);
};
