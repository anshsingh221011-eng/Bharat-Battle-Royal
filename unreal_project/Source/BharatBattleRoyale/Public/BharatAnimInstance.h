#pragma once

#include "CoreMinimal.h"
#include "Animation/AnimInstance.h"
#include "BharatCharacter.h"
#include "BharatAnimInstance.generated.h"

/**
 * Native C++ Animation Blueprint base class exposing locomotion, blend, crouch,
 * swimming, skydiving, parachuting, landing, turning, vaulting, climbing,
 * and emote state variables for smooth Animation Graph blending.
 */
UCLASS(Blueprintable)
class BHARATBATTLEROYALE_API UBharatAnimInstance : public UAnimInstance
{
    GENERATED_BODY()

public:
    virtual void NativeInitializeAnimation() override;
    virtual void NativeUpdateAnimation(float DeltaSeconds) override;

protected:
    UPROPERTY(BlueprintReadOnly, Category="Bharat|Anim")
    TObjectPtr<ABharatCharacter> OwnerCharacter;

    UPROPERTY(BlueprintReadOnly, Category="Bharat|Anim")
    float GroundSpeed = 0.f;

    UPROPERTY(BlueprintReadOnly, Category="Bharat|Anim")
    float VerticalSpeed = 0.f;

    UPROPERTY(BlueprintReadOnly, Category="Bharat|Anim")
    float DirectionAngle = 0.f;

    UPROPERTY(BlueprintReadOnly, Category="Bharat|Anim")
    bool bIsFalling = false;

    UPROPERTY(BlueprintReadOnly, Category="Bharat|Anim")
    bool bIsAscending = false;

    UPROPERTY(BlueprintReadOnly, Category="Bharat|Anim")
    bool bIsSkydiving = false;

    UPROPERTY(BlueprintReadOnly, Category="Bharat|Anim")
    bool bIsParachuting = false;

    UPROPERTY(BlueprintReadOnly, Category="Bharat|Anim")
    bool bIsLanding = false;

    UPROPERTY(BlueprintReadOnly, Category="Bharat|Anim")
    bool bIsTurning = false;

    UPROPERTY(BlueprintReadOnly, Category="Bharat|Anim")
    bool bIsCrouching = false;

    UPROPERTY(BlueprintReadOnly, Category="Bharat|Anim")
    bool bIsSwimming = false;

    UPROPERTY(BlueprintReadOnly, Category="Bharat|Anim")
    bool bIsSliding = false;

    UPROPERTY(BlueprintReadOnly, Category="Bharat|Anim")
    bool bIsVaultingOrClimbing = false;

    UPROPERTY(BlueprintReadOnly, Category="Bharat|Anim")
    EBharatMoveState MoveState = EBharatMoveState::Idle;

    UPROPERTY(BlueprintReadOnly, Category="Bharat|Anim")
    FName ActiveEmoteId = NAME_None;
};
