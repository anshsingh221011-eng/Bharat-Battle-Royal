#include "BharatAnimInstance.h"
#include "GameFramework/CharacterMovementComponent.h"

void UBharatAnimInstance::NativeInitializeAnimation()
{
    Super::NativeInitializeAnimation();
    OwnerCharacter = Cast<ABharatCharacter>(TryGetPawnOwner());
}

void UBharatAnimInstance::NativeUpdateAnimation(float DeltaSeconds)
{
    Super::NativeUpdateAnimation(DeltaSeconds);

    if (!OwnerCharacter)
    {
        OwnerCharacter = Cast<ABharatCharacter>(TryGetPawnOwner());
    }
    if (!OwnerCharacter) return;

    const FVector Vel = OwnerCharacter->GetVelocity();
    GroundSpeed = Vel.Size2D();
    VerticalSpeed = Vel.Z;
    if (GroundSpeed > 1.f)
    {
        const FRotator ActorRot = OwnerCharacter->GetActorRotation();
        const FVector Fwd = ActorRot.Vector();
        const FVector Right = FRotationMatrix(ActorRot).GetUnitAxis(EAxis::Y);
        const FVector Vel2D = FVector(Vel.X, Vel.Y, 0.f).GetSafeNormal();
        DirectionAngle = FMath::RadiansToDegrees(FMath::Atan2(FVector::DotProduct(Vel2D, Right), FVector::DotProduct(Vel2D, Fwd)));
    }
    else
    {
        DirectionAngle = 0.f;
    }

    if (const UCharacterMovementComponent* CMC = OwnerCharacter->GetCharacterMovement())
    {
        bIsFalling = CMC->IsFalling();
        bIsAscending = bIsFalling && VerticalSpeed > 40.f;
        bIsCrouching = CMC->IsCrouching();
        bIsSwimming = CMC->IsSwimming();
    }

    MoveState = OwnerCharacter->GetMoveState();
    bIsSkydiving = OwnerCharacter->IsSkydiving() || OwnerCharacter->IsInAircraftEntry();
    bIsParachuting = OwnerCharacter->IsParachuting();
    bIsLanding = OwnerCharacter->IsLandingRecovery();
    bIsTurning = OwnerCharacter->IsTurningInPlace();
    bIsSliding = (MoveState == EBharatMoveState::Slide);
    bIsVaultingOrClimbing = (MoveState == EBharatMoveState::Vault || MoveState == EBharatMoveState::Climb);
    ActiveEmoteId = OwnerCharacter->GetActiveEmoteId();
}
