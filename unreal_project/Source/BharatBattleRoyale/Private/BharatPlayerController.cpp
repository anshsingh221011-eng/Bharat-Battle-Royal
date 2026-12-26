#include "BharatPlayerController.h"
#include "BharatBattleRoyale.h"
#include "BharatCharacter.h"
#include "BharatGameInstance.h"
#include "BharatSaveGame.h"
#include "BharatUIRootWidget.h"
#include "Blueprint/UserWidget.h"
#include "Engine/LocalPlayer.h"
#include "EnhancedInputComponent.h"
#include "EnhancedInputSubsystems.h"

void ABharatPlayerController::BeginPlay()
{
    Super::BeginPlay();

#if PLATFORM_ANDROID
    bIsTouchDevice = true;
#endif

    if (ULocalPlayer* LP = GetLocalPlayer())
    {
        if (UEnhancedInputLocalPlayerSubsystem* InputSub = LP->GetSubsystem<UEnhancedInputLocalPlayerSubsystem>())
        {
            if (DefaultMappingContext)
            {
                if (!InputSub->HasMappingContext(DefaultMappingContext))
                {
                    InputSub->AddMappingContext(DefaultMappingContext, 0);
                }
            }
            else
            {
                UE_LOG(LogBharatUI, Warning, TEXT("DefaultMappingContext not assigned on %s — assign /Game/Input/IMC_BharatDefault in BP_BharatPlayerController."), *GetName());
            }
        }
    }

    ApplySavedPreferencesToPawn(GetPawn());

    if (IsLocalController())
    {
        if (UIRootWidgetClass)
        {
            ActiveUIRoot = CreateWidget<UBharatUIRootWidget>(this, UIRootWidgetClass);
            if (ActiveUIRoot)
            {
                ActiveUIRoot->AddToViewport();
            }
        }
        else
        {
            UE_LOG(LogBharatUI, Warning, TEXT("UIRootWidgetClass not assigned on %s — assign WBP_BharatRoot in BP_BharatPlayerController."), *GetName());
        }
    }
}

void ABharatPlayerController::OnPossess(APawn* InPawn)
{
    Super::OnPossess(InPawn);
    ApplySavedPreferencesToPawn(InPawn);
}

void ABharatPlayerController::AcknowledgePossession(APawn* P)
{
    Super::AcknowledgePossession(P);
    ApplySavedPreferencesToPawn(P);
}

void ABharatPlayerController::ApplySavedPreferencesToPawn(APawn* TargetPawn)
{
    ABharatCharacter* Char = Cast<ABharatCharacter>(TargetPawn);
    if (!Char)
    {
        return;
    }

    if (const UBharatGameInstance* GI = GetGameInstance<UBharatGameInstance>())
    {
        if (const UBharatSaveGame* Save = GI->GetSaveData())
        {
            Char->SetCameraPreferences(Save->CameraSensitivity, Save->bInvertLookY);
            Char->SetSprintHoldMode(Save->bSprintHoldMode);
            Char->ApplyCustomization(Save->EquippedOutfitId, Save->EquippedHeadgearId, Save->AccentColor);
            Char->SetFavoriteEmote(Save->FavoriteEmoteId);
        }
    }
}

void ABharatPlayerController::SetupInputComponent()
{
    Super::SetupInputComponent();

    if (UEnhancedInputComponent* EIC = Cast<UEnhancedInputComponent>(InputComponent))
    {
        if (IA_Pause)
        {
            EIC->BindAction(IA_Pause, ETriggerEvent::Started, this, &ABharatPlayerController::TogglePauseMenu);
        }
    }
}

void ABharatPlayerController::TogglePauseMenu()
{
    if (ActiveUIRoot)
    {
        const EBharatScreenId Cur = ActiveUIRoot->GetCurrentScreen();
        if (Cur == EBharatScreenId::Splash || Cur == EBharatScreenId::Loading)
        {
            return;
        }
    }

    bGamePaused = !bGamePaused;
    SetPause(bGamePaused);
    ApplyInputModeForPauseState(bGamePaused);

    if (ActiveUIRoot)
    {
        if (bGamePaused)
        {
            const EBharatScreenId Cur = ActiveUIRoot->GetCurrentScreen();
            if (Cur != EBharatScreenId::Pause)
            {
                PrePauseScreen = Cur;
            }
            ActiveUIRoot->SetActiveScreen(EBharatScreenId::Pause);
        }
        else
        {
            ActiveUIRoot->SetActiveScreen(PrePauseScreen, false);
        }
    }
}

void ABharatPlayerController::ApplyInputModeForPauseState(bool bPaused)
{
    bShowMouseCursor = bPaused;
    if (bPaused)
    {
        FInputModeGameAndUI Mode;
        Mode.SetLockMouseToViewportBehavior(EMouseLockMode::DoNotLock);
        Mode.SetHideCursorDuringCapture(false);
        SetInputMode(Mode);
    }
    else
    {
        FInputModeGameOnly Mode;
        SetInputMode(Mode);
    }
}

void ABharatPlayerController::NavigateToScreen(EBharatScreenId ScreenId)
{
    if (ActiveUIRoot)
    {
        ActiveUIRoot->SetActiveScreen(ScreenId);
    }
}
