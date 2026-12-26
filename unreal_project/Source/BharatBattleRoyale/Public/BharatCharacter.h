#pragma once

#include "CoreMinimal.h"
#include "Engine/NetSerialization.h"
#include "GameFramework/Character.h"
#include "BharatTypes.h"
#include "BharatCharacter.generated.h"

class USpringArmComponent;
class UCameraComponent;
class UInputAction;
struct FInputActionValue;

UENUM(BlueprintType)
enum class EBharatMoveState : uint8
{
    Idle,
    Walk,
    Run,
    Sprint,
    Jump,
    Fall,
    Skydive,
    Parachute,
    Crouch,
    Slide,
    Vault,
    Climb,
    Swim,
    Land,
    Turn,
    Emote
};

UCLASS()
class BHARATBATTLEROYALE_API ABharatCharacter : public ACharacter
{
    GENERATED_BODY()

public:
    ABharatCharacter();

    virtual void BeginPlay() override;
    virtual void Tick(float DeltaTime) override;
    virtual void SetupPlayerInputComponent(UInputComponent* PlayerInputComponent) override;
    virtual void Landed(const FHitResult& Hit) override;
    virtual void GetLifetimeReplicatedProps(TArray<FLifetimeProperty>& OutLifetimeProps) const override;

    UFUNCTION(BlueprintCallable, Category="Bharat|Movement")
    void HandleMoveInput(const FVector2D& InputAxis);

    UFUNCTION(BlueprintCallable, Category="Bharat|Movement")
    void HandleLookInput(const FVector2D& LookAxis);

    UFUNCTION(BlueprintCallable, Category="Bharat|Movement")
    void StartSprint();

    UFUNCTION(BlueprintCallable, Category="Bharat|Movement")
    void StopSprint();

    UFUNCTION(BlueprintCallable, Category="Bharat|Movement")
    void TriggerCrouchOrSlide();

    UFUNCTION(BlueprintCallable, Category="Bharat|Movement")
    void TryVaultOrClimb();

    UFUNCTION(BlueprintCallable, Category="Bharat|Aerial")
    void EnterAerialEntry(const FVector& AircraftLocation);

    UFUNCTION(BlueprintCallable, Category="Bharat|Aerial")
    void ExitAircraftAndSkydive();

    UFUNCTION(BlueprintCallable, Category="Bharat|Aerial")
    void DeployParachute();

    UFUNCTION(BlueprintPure, Category="Bharat|Aerial")
    float GetAltitudeAboveGround() const;

    UFUNCTION(BlueprintPure, Category="Bharat|Aerial")
    bool IsInAircraftEntry() const { return bInAircraftEntry; }

    UFUNCTION(BlueprintPure, Category="Bharat|Aerial")
    bool IsSkydiving() const { return bIsSkydiving; }

    UFUNCTION(BlueprintPure, Category="Bharat|Aerial")
    bool IsParachuting() const { return bIsParachuting; }

    UFUNCTION(BlueprintPure, Category="Bharat|Movement")
    bool IsLandingRecovery() const { return LandRecoveryTimer > 0.f; }

    UFUNCTION(BlueprintPure, Category="Bharat|Movement")
    bool IsTurningInPlace() const { return bTurningInPlace; }

    UFUNCTION(BlueprintPure, Category="Bharat|Movement")
    EBharatSurfaceType DetectSurfaceType() const;

    UFUNCTION(BlueprintCallable, Category="Bharat|Movement")
    void PlayEmote(FName EmoteId);

    UFUNCTION(BlueprintCallable, Category="Bharat|Customization")
    void ApplyCustomization(FName OutfitId, FName HeadgearId, FLinearColor AccentColor);

    UFUNCTION(BlueprintCallable, Category="Bharat|Customization")
    void SetFavoriteEmote(FName EmoteId);

    UFUNCTION(BlueprintPure, Category="Bharat|Movement")
    EBharatMoveState GetMoveState() const { return CurrentMoveState; }

    UFUNCTION(BlueprintPure, Category="Bharat|Movement")
    float GetStaminaNormalized() const { return Stamina; }

    UFUNCTION(BlueprintPure, Category="Bharat|Movement")
    float GetGroundSpeed() const { return GetVelocity().Size2D(); }

    UFUNCTION(BlueprintPure, Category="Bharat|Movement")
    FName GetActiveEmoteId() const { return ActiveEmoteId; }

    UFUNCTION(BlueprintPure, Category="Bharat|Customization")
    FName GetEquippedOutfitId() const { return EquippedOutfitId; }

    UFUNCTION(BlueprintPure, Category="Bharat|Customization")
    FName GetEquippedHeadgearId() const { return EquippedHeadgearId; }

    UFUNCTION(BlueprintPure, Category="Bharat|Customization")
    FLinearColor GetEquippedAccentColor() const { return EquippedAccentColor; }

    UFUNCTION(BlueprintPure, Category="Bharat|Customization")
    FName GetFavoriteEmoteId() const { return FavoriteEmoteId; }

    UFUNCTION(BlueprintPure, Category="Bharat|Movement")
    bool CanVaultOrClimb(FName& OutActionLabel) const;

    UFUNCTION(BlueprintPure, Category="Bharat|Safety")
    float GetWorldMinSafeZ() const { return WorldMinSafeZ; }

    UFUNCTION(BlueprintPure, Category="Bharat|Camera")
    float GetCameraProbeSize() const;

    void SetCameraPreferences(float Sensitivity, bool bInvertY);
    void SetSprintHoldMode(bool bHoldMode) { bSprintHoldMode = bHoldMode; }

protected:
    UPROPERTY(VisibleAnywhere, BlueprintReadOnly, Category="Camera")
    TObjectPtr<USpringArmComponent> CameraBoom;

    UPROPERTY(VisibleAnywhere, BlueprintReadOnly, Category="Camera")
    TObjectPtr<UCameraComponent> FollowCamera;

    UPROPERTY(EditDefaultsOnly, Category="Bharat|Input")
    TObjectPtr<UInputAction> IA_Move;

    UPROPERTY(EditDefaultsOnly, Category="Bharat|Input")
    TObjectPtr<UInputAction> IA_Look;

    UPROPERTY(EditDefaultsOnly, Category="Bharat|Input")
    TObjectPtr<UInputAction> IA_Jump;

    UPROPERTY(EditDefaultsOnly, Category="Bharat|Input")
    TObjectPtr<UInputAction> IA_Sprint;

    UPROPERTY(EditDefaultsOnly, Category="Bharat|Input")
    TObjectPtr<UInputAction> IA_CrouchSlide;

    UPROPERTY(EditDefaultsOnly, Category="Bharat|Input")
    TObjectPtr<UInputAction> IA_VaultClimb;

    UPROPERTY(EditDefaultsOnly, Category="Bharat|Input")
    TObjectPtr<UInputAction> IA_Emote;

    UPROPERTY(EditDefaultsOnly, Category="Bharat|Movement")
    float WalkSpeed = 360.f;

    UPROPERTY(EditDefaultsOnly, Category="Bharat|Movement")
    float RunSpeed = 600.f;

    UPROPERTY(EditDefaultsOnly, Category="Bharat|Movement")
    float SprintSpeed = 890.f;

    UPROPERTY(EditDefaultsOnly, Category="Bharat|Movement")
    float CrouchSpeed = 270.f;

    UPROPERTY(EditDefaultsOnly, Category="Bharat|Movement")
    float SlideSpeed = 820.f;

    UPROPERTY(EditDefaultsOnly, Category="Bharat|Movement")
    float SlideImpulse = 620.f;

    UPROPERTY(EditDefaultsOnly, Category="Bharat|Movement")
    float SlideDuration = 0.65f;

    UPROPERTY(EditDefaultsOnly, Category="Bharat|Movement")
    float VaultTraceDistance = 155.f;

    UPROPERTY(EditDefaultsOnly, Category="Bharat|Movement")
    float ClimbMaxHeightCm = 320.f;

    UPROPERTY(EditDefaultsOnly, Category="Bharat|Aerial")
    float SkydiveMaxFallSpeed = 3600.f;

    UPROPERTY(EditDefaultsOnly, Category="Bharat|Aerial")
    float ParachuteMaxFallSpeed = 520.f;

    UPROPERTY(EditDefaultsOnly, Category="Bharat|Aerial")
    float AutoParachuteAltitudeCm = 14000.f;

    UPROPERTY(EditDefaultsOnly, Category="Bharat|Safety")
    float WorldMinSafeZ = -4000.f;

    UPROPERTY(EditDefaultsOnly, Category="Bharat|Camera")
    float DefaultCameraFOV = 78.f;

    UPROPERTY(EditDefaultsOnly, Category="Bharat|Camera")
    float SprintCameraFOV = 90.f;

    UPROPERTY(EditDefaultsOnly, Category="Bharat|Camera")
    float SlideCameraFOV = 94.f;

    UPROPERTY(EditDefaultsOnly, Category="Bharat|Camera")
    float SkydiveCameraFOV = 100.f;

    UPROPERTY(ReplicatedUsing=OnRep_MoveState, BlueprintReadOnly, Category="Bharat|Movement")
    EBharatMoveState CurrentMoveState = EBharatMoveState::Idle;

    UPROPERTY(Replicated, BlueprintReadOnly, Category="Bharat|Movement")
    FName ActiveEmoteId = NAME_None;

    UPROPERTY(ReplicatedUsing=OnRep_Customization, BlueprintReadOnly, Category="Bharat|Customization")
    FName EquippedOutfitId = TEXT("BanarasStrider");

    UPROPERTY(ReplicatedUsing=OnRep_Customization, BlueprintReadOnly, Category="Bharat|Customization")
    FName EquippedHeadgearId = TEXT("TacticalVisor");

    UPROPERTY(ReplicatedUsing=OnRep_Customization, BlueprintReadOnly, Category="Bharat|Customization")
    FLinearColor EquippedAccentColor = FLinearColor(1.f, 0.48f, 0.09f, 1.f);

    UPROPERTY(EditAnywhere, BlueprintReadWrite, Category="Bharat|Customization")
    FName FavoriteEmoteId = TEXT("Namaste");

    UPROPERTY(BlueprintReadOnly, Category="Bharat|Movement")
    float Stamina = 1.0f;

    UPROPERTY(ReplicatedUsing=OnRep_Sprinting, BlueprintReadOnly, Category="Bharat|Movement")
    bool bWantsSprint = false;

    UPROPERTY(ReplicatedUsing=OnRep_AerialState, BlueprintReadOnly, Category="Bharat|Aerial")
    bool bInAircraftEntry = false;

    UPROPERTY(ReplicatedUsing=OnRep_AerialState, BlueprintReadOnly, Category="Bharat|Aerial")
    bool bIsSkydiving = false;

    UPROPERTY(ReplicatedUsing=OnRep_AerialState, BlueprintReadOnly, Category="Bharat|Aerial")
    bool bIsParachuting = false;

    UFUNCTION()
    void OnRep_MoveState();

    UFUNCTION()
    void OnRep_Sprinting();

    UFUNCTION()
    void OnRep_AerialState();

    UFUNCTION()
    void OnRep_Customization();

    UFUNCTION(Server, Reliable)
    void ServerSetMoveState(EBharatMoveState NewState, FName EmoteId);

    UFUNCTION(Server, Reliable)
    void ServerSetSprinting(bool bSprintRequested);

    UFUNCTION(Server, Reliable)
    void ServerRequestVaultOrClimb(FVector_NetQuantize ExpectedTargetLocation, bool bIsClimb);

    UFUNCTION(Server, Reliable)
    void ServerExitAircraftAndSkydive();

    UFUNCTION(Server, Reliable)
    void ServerDeployParachute();

    UFUNCTION(Server, Reliable)
    void ServerApplyCustomization(FName OutfitId, FName HeadgearId, FLinearColor AccentColor);

    bool ComputeValidatedVaultTarget(FVector& OutTargetLocation, FName& OutActionLabel) const;
    bool IsCapsuleClearAt(const FVector& Location) const;
    void ApplyAerialMovementTuning();
    void ClearAerialStateAndRestoreGround();
    void UpdateAerialDescent(float DeltaTime);
    void CheckFallThroughWorldSafety();
    void UpdateMoveState(float DeltaTime);
    void UpdateCameraFOV(float DeltaTime);
    void UpdateStamina(float DeltaTime);
    void ApplySprintSpeed();
    void ApplyAccentMaterialParameters();
    void StopSlide();
    void StopEmote();
    void OnEnhancedMove(const FInputActionValue& Value);
    void OnEnhancedLook(const FInputActionValue& Value);
    void OnEnhancedEmote();

private:
    float SlideTimeRemaining = 0.f;
    float LandRecoveryTimer = 0.f;
    float VaultTimeRemaining = 0.f;
    FVector VaultTargetLocation = FVector::ZeroVector;
    FVector LastSafeGroundedLocation = FVector::ZeroVector;
    float EmoteTimeRemaining = 0.f;
    float PreviousYaw = 0.f;
    float CameraSensitivityScale = 1.0f;
    float DefaultGroundFriction = 8.0f;
    float DefaultBrakingDeceleration = 1800.f;
    float DefaultGravityScale = 1.0f;
    float DefaultAirControl = 0.42f;
    bool bInvertLookY = false;
    bool bSprintHoldMode = false;
    bool bSprintExhausted = false;
    bool bTurningInPlace = false;
};
