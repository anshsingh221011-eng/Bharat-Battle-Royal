#include "BharatCharacter.h"
#include "BharatBattleRoyale.h"
#include "Camera/CameraComponent.h"
#include "CollisionQueryParams.h"
#include "Components/CapsuleComponent.h"
#include "Components/SkeletalMeshComponent.h"
#include "Engine/World.h"
#include "EnhancedInputComponent.h"
#include "GameFramework/CharacterMovementComponent.h"
#include "GameFramework/SpringArmComponent.h"
#include "InputActionValue.h"
#include "Materials/MaterialInstanceDynamic.h"
#include "Net/UnrealNetwork.h"
#include "PhysicalMaterials/PhysicalMaterial.h"

ABharatCharacter::ABharatCharacter()
{
    PrimaryActorTick.bCanEverTick = true;
    bReplicates = true;
    SetReplicateMovement(true);

    UCapsuleComponent* Capsule = GetCapsuleComponent();
    Capsule->InitCapsuleSize(38.f, 92.f);
    Capsule->SetCollisionProfileName(TEXT("Pawn"));

    CameraBoom = CreateDefaultSubobject<USpringArmComponent>(TEXT("CameraBoom"));
    CameraBoom->SetupAttachment(RootComponent);
    CameraBoom->TargetArmLength = 420.f;
    CameraBoom->SocketOffset = FVector(0.f, 52.f, 58.f);
    CameraBoom->bUsePawnControlRotation = true;
    CameraBoom->bDoCollisionTest = true;
    CameraBoom->ProbeSize = 18.f;
    CameraBoom->ProbeChannel = ECC_Camera;
    CameraBoom->bEnableCameraLag = true;
    CameraBoom->CameraLagSpeed = 11.f;
    CameraBoom->bEnableCameraRotationLag = true;
    CameraBoom->CameraRotationLagSpeed = 13.f;

    FollowCamera = CreateDefaultSubobject<UCameraComponent>(TEXT("FollowCamera"));
    FollowCamera->SetupAttachment(CameraBoom, USpringArmComponent::SocketName);
    FollowCamera->bUsePawnControlRotation = false;
    FollowCamera->FieldOfView = DefaultCameraFOV;

    bUseControllerRotationYaw = false;
    bUseControllerRotationPitch = false;
    bUseControllerRotationRoll = false;

    UCharacterMovementComponent* CMC = GetCharacterMovement();
    CMC->bOrientRotationToMovement = true;
    CMC->RotationRate = FRotator(0.f, 540.f, 0.f);
    CMC->MaxWalkSpeed = RunSpeed;
    CMC->MaxWalkSpeedCrouched = CrouchSpeed;
    CMC->JumpZVelocity = 620.f;
    CMC->AirControl = DefaultAirControl;
    CMC->GroundFriction = DefaultGroundFriction;
    CMC->BrakingDecelerationWalking = DefaultBrakingDeceleration;
    CMC->MaxStepHeight = 45.f;
    CMC->SetWalkableFloorAngle(48.f);
    CMC->SetCrouchedHalfHeight(62.f);
    CMC->PerchRadiusThreshold = 15.f;
    CMC->bUseFlatBaseForFloorChecks = true;
    CMC->NavAgentProps.bCanCrouch = true;
    CMC->GetNavAgentPropertiesRef().bCanSwim = true;
    CMC->MaxSwimSpeed = 380.f;
}

void ABharatCharacter::BeginPlay()
{
    Super::BeginPlay();
    PreviousYaw = GetActorRotation().Yaw;
    LastSafeGroundedLocation = GetActorLocation();

    if (const UCharacterMovementComponent* CMC = GetCharacterMovement())
    {
        DefaultGroundFriction = CMC->GroundFriction;
        DefaultBrakingDeceleration = CMC->BrakingDecelerationWalking;
        DefaultGravityScale = CMC->GravityScale;
        DefaultAirControl = CMC->AirControl;
    }

    ApplyAccentMaterialParameters();
}

void ABharatCharacter::Tick(float DeltaTime)
{
    Super::Tick(DeltaTime);

    if (VaultTimeRemaining > 0.f)
    {
        VaultTimeRemaining -= DeltaTime;
        const FVector Next = FMath::VInterpTo(GetActorLocation(), VaultTargetLocation, DeltaTime, 12.f);
        SetActorLocation(Next, true);
        if (VaultTimeRemaining <= 0.f)
        {
            GetCharacterMovement()->SetMovementMode(MOVE_Walking);
        }
    }

    if (SlideTimeRemaining > 0.f)
    {
        SlideTimeRemaining -= DeltaTime;
        if (SlideTimeRemaining <= 0.f)
        {
            StopSlide();
        }
    }

    if (LandRecoveryTimer > 0.f)
    {
        LandRecoveryTimer = FMath::Max(0.f, LandRecoveryTimer - DeltaTime);
    }

    if (EmoteTimeRemaining > 0.f)
    {
        EmoteTimeRemaining -= DeltaTime;
        if (EmoteTimeRemaining <= 0.f || GetVelocity().Size2D() > 25.f)
        {
            StopEmote();
        }
    }

    if (bIsSkydiving || bIsParachuting)
    {
        UpdateAerialDescent(DeltaTime);
    }

    if (GetCharacterMovement()->IsMovingOnGround() && GetActorLocation().Z > WorldMinSafeZ + 200.f)
    {
        LastSafeGroundedLocation = GetActorLocation();
    }

    CheckFallThroughWorldSafety();
    UpdateStamina(DeltaTime);
    UpdateMoveState(DeltaTime);
    UpdateCameraFOV(DeltaTime);
    PreviousYaw = GetActorRotation().Yaw;
}

void ABharatCharacter::SetupPlayerInputComponent(UInputComponent* PlayerInputComponent)
{
    Super::SetupPlayerInputComponent(PlayerInputComponent);

    if (UEnhancedInputComponent* EIC = Cast<UEnhancedInputComponent>(PlayerInputComponent))
    {
        if (IA_Move)
        {
            EIC->BindAction(IA_Move, ETriggerEvent::Triggered, this, &ABharatCharacter::OnEnhancedMove);
        }
        if (IA_Look)
        {
            EIC->BindAction(IA_Look, ETriggerEvent::Triggered, this, &ABharatCharacter::OnEnhancedLook);
        }
        if (IA_Jump)
        {
            EIC->BindAction(IA_Jump, ETriggerEvent::Started, this, &ACharacter::Jump);
            EIC->BindAction(IA_Jump, ETriggerEvent::Completed, this, &ACharacter::StopJumping);
        }
        if (IA_Sprint)
        {
            EIC->BindAction(IA_Sprint, ETriggerEvent::Started, this, &ABharatCharacter::StartSprint);
            EIC->BindAction(IA_Sprint, ETriggerEvent::Completed, this, &ABharatCharacter::StopSprint);
        }
        if (IA_CrouchSlide)
        {
            EIC->BindAction(IA_CrouchSlide, ETriggerEvent::Started, this, &ABharatCharacter::TriggerCrouchOrSlide);
        }
        if (IA_VaultClimb)
        {
            EIC->BindAction(IA_VaultClimb, ETriggerEvent::Started, this, &ABharatCharacter::TryVaultOrClimb);
        }
        if (IA_Emote)
        {
            EIC->BindAction(IA_Emote, ETriggerEvent::Started, this, &ABharatCharacter::OnEnhancedEmote);
        }

        if (!IA_Move || !IA_Look)
        {
            UE_LOG(LogBharat, Warning, TEXT("Missing Enhanced Input assets on %s — assign IA_Move..IA_Emote in BP_BharatCharacter."), *GetName());
        }
    }
}

void ABharatCharacter::Landed(const FHitResult& Hit)
{
    Super::Landed(Hit);
    const bool bWasAerial = bIsSkydiving || bIsParachuting || bInAircraftEntry;
    if (bWasAerial)
    {
        ClearAerialStateAndRestoreGround();
    }
    LandRecoveryTimer = bWasAerial ? 0.42f : 0.22f;
    CurrentMoveState = EBharatMoveState::Land;
}

float ABharatCharacter::GetCameraProbeSize() const
{
    return CameraBoom ? CameraBoom->ProbeSize : 0.f;
}

void ABharatCharacter::OnEnhancedMove(const FInputActionValue& Value)
{
    HandleMoveInput(Value.Get<FVector2D>());
}

void ABharatCharacter::OnEnhancedLook(const FInputActionValue& Value)
{
    HandleLookInput(Value.Get<FVector2D>());
}

void ABharatCharacter::OnEnhancedEmote()
{
    PlayEmote(FavoriteEmoteId.IsNone() ? FName(TEXT("Namaste")) : FavoriteEmoteId);
}

void ABharatCharacter::HandleMoveInput(const FVector2D& InputAxis)
{
    if (!Controller || InputAxis.IsNearlyZero() || bInAircraftEntry)
    {
        return;
    }

    if (ActiveEmoteId != NAME_None)
    {
        StopEmote();
    }

    const FRotator ControlRot = Controller->GetControlRotation();
    const FRotator YawRot(0.f, ControlRot.Yaw, 0.f);
    const FVector Forward = FRotationMatrix(YawRot).GetUnitAxis(EAxis::X);
    const FVector Right = FRotationMatrix(YawRot).GetUnitAxis(EAxis::Y);

    AddMovementInput(Forward, InputAxis.Y);
    AddMovementInput(Right, InputAxis.X);
}

void ABharatCharacter::HandleLookInput(const FVector2D& LookAxis)
{
    const float PitchSign = bInvertLookY ? -1.f : 1.f;
    AddControllerYawInput(LookAxis.X * CameraSensitivityScale);
    AddControllerPitchInput(LookAxis.Y * CameraSensitivityScale * PitchSign);
}

void ABharatCharacter::SetCameraPreferences(float Sensitivity, bool bInvertY)
{
    CameraSensitivityScale = FMath::Clamp(Sensitivity, 0.3f, 2.5f);
    bInvertLookY = bInvertY;
}

void ABharatCharacter::ApplySprintSpeed()
{
    if (SlideTimeRemaining > 0.f)
    {
        return;
    }
    const bool bCanSprint = bWantsSprint && !bSprintExhausted && !bIsCrouched && !bInAircraftEntry && !bIsSkydiving && !bIsParachuting;
    GetCharacterMovement()->MaxWalkSpeed = bCanSprint ? SprintSpeed : RunSpeed;
}

void ABharatCharacter::StartSprint()
{
    if (bInAircraftEntry || bIsSkydiving || bIsParachuting)
    {
        return;
    }
    if (bIsCrouched)
    {
        UnCrouch();
    }
    bWantsSprint = true;
    ApplySprintSpeed();
    if (IsLocallyControlled() && !HasAuthority())
    {
        ServerSetSprinting(true);
    }
}

void ABharatCharacter::StopSprint()
{
    bWantsSprint = false;
    ApplySprintSpeed();
    if (IsLocallyControlled() && !HasAuthority())
    {
        ServerSetSprinting(false);
    }
}

void ABharatCharacter::TriggerCrouchOrSlide()
{
    if (bInAircraftEntry || bIsSkydiving || bIsParachuting)
    {
        return;
    }

    UCharacterMovementComponent* CMC = GetCharacterMovement();
    const float Speed = GetVelocity().Size2D();
    if (Speed > RunSpeed * 0.8f && CMC->IsMovingOnGround() && SlideTimeRemaining <= 0.f)
    {
        SlideTimeRemaining = SlideDuration;
        Crouch();
        CMC->GroundFriction = 0.25f;
        CMC->BrakingDecelerationWalking = 240.f;
        CMC->MaxWalkSpeedCrouched = SlideSpeed;
        LaunchCharacter(GetActorForwardVector() * SlideImpulse, false, false);
        Stamina = FMath::Clamp(Stamina - 0.14f, 0.f, 1.f);
        CurrentMoveState = EBharatMoveState::Slide;
        if (IsLocallyControlled() && !HasAuthority())
        {
            ServerSetMoveState(CurrentMoveState, NAME_None);
        }
        return;
    }

    if (SlideTimeRemaining > 0.f)
    {
        StopSlide();
        return;
    }

    if (bIsCrouched)
    {
        UnCrouch();
    }
    else
    {
        Crouch();
    }
}

void ABharatCharacter::StopSlide()
{
    SlideTimeRemaining = 0.f;
    if (UCharacterMovementComponent* CMC = GetCharacterMovement())
    {
        CMC->GroundFriction = DefaultGroundFriction;
        CMC->BrakingDecelerationWalking = DefaultBrakingDeceleration;
        CMC->MaxWalkSpeedCrouched = CrouchSpeed;
    }
    UnCrouch();
    ApplySprintSpeed();
}

void ABharatCharacter::EnterAerialEntry(const FVector& AircraftLocation)
{
    StopSlide();
    StopEmote();
    bInAircraftEntry = true;
    bIsSkydiving = false;
    bIsParachuting = false;
    SetActorLocation(AircraftLocation, false, nullptr, ETeleportType::TeleportPhysics);
    if (UCharacterMovementComponent* CMC = GetCharacterMovement())
    {
        CMC->StopMovementImmediately();
        CMC->SetMovementMode(MOVE_Flying);
        CMC->GravityScale = 0.f;
    }
    CurrentMoveState = EBharatMoveState::Skydive;
}

void ABharatCharacter::ExitAircraftAndSkydive()
{
    if (!bInAircraftEntry)
    {
        return;
    }
    bInAircraftEntry = false;
    bIsSkydiving = true;
    bIsParachuting = false;
    ApplyAerialMovementTuning();
    CurrentMoveState = EBharatMoveState::Skydive;
    if (IsLocallyControlled() && !HasAuthority())
    {
        ServerExitAircraftAndSkydive();
    }
}

void ABharatCharacter::DeployParachute()
{
    if (bIsParachuting)
    {
        return;
    }
    if (!bIsSkydiving && GetAltitudeAboveGround() < 450.f)
    {
        return;
    }
    bInAircraftEntry = false;
    bIsSkydiving = false;
    bIsParachuting = true;
    ApplyAerialMovementTuning();
    CurrentMoveState = EBharatMoveState::Parachute;
    if (IsLocallyControlled() && !HasAuthority())
    {
        ServerDeployParachute();
    }
}

void ABharatCharacter::ApplyAerialMovementTuning()
{
    UCharacterMovementComponent* CMC = GetCharacterMovement();
    if (!CMC) return;

    CMC->SetMovementMode(MOVE_Falling);
    if (bIsSkydiving)
    {
        CMC->GravityScale = 0.85f;
        CMC->AirControl = 0.55f;
        CMC->MaxWalkSpeed = 1200.f;
    }
    else if (bIsParachuting)
    {
        CMC->GravityScale = 0.18f;
        CMC->AirControl = 0.85f;
        CMC->MaxWalkSpeed = 760.f;
        FVector Vel = CMC->Velocity;
        Vel.Z = FMath::Max(Vel.Z, -ParachuteMaxFallSpeed);
        CMC->Velocity = Vel;
    }
}

void ABharatCharacter::ClearAerialStateAndRestoreGround()
{
    bInAircraftEntry = false;
    bIsSkydiving = false;
    bIsParachuting = false;
    if (UCharacterMovementComponent* CMC = GetCharacterMovement())
    {
        CMC->GravityScale = DefaultGravityScale;
        CMC->AirControl = DefaultAirControl;
        CMC->SetMovementMode(MOVE_Walking);
    }
    ApplySprintSpeed();
}

void ABharatCharacter::UpdateAerialDescent(float DeltaTime)
{
    UCharacterMovementComponent* CMC = GetCharacterMovement();
    if (!CMC) return;

    const float MaxDownSpeed = bIsParachuting ? ParachuteMaxFallSpeed : SkydiveMaxFallSpeed;
    if (CMC->Velocity.Z < -MaxDownSpeed)
    {
        CMC->Velocity.Z = FMath::FInterpTo(CMC->Velocity.Z, -MaxDownSpeed, DeltaTime, 6.f);
    }

    if (bIsSkydiving)
    {
        const float Altitude = GetAltitudeAboveGround();
        if (Altitude > 0.f && Altitude <= AutoParachuteAltitudeCm)
        {
            DeployParachute();
        }
    }

    // Ground safety sweep to avoid high-speed tunneling during descent.
    if (UWorld* World = GetWorld())
    {
        const float HalfHeight = GetCapsuleComponent()->GetScaledCapsuleHalfHeight();
        FHitResult GroundHit;
        FCollisionQueryParams Params;
        Params.AddIgnoredActor(this);
        const FVector Start = GetActorLocation();
        const FVector End = Start - FVector(0.f, 0.f, HalfHeight + 48.f);
        if (World->LineTraceSingleByChannel(GroundHit, Start, End, ECC_WorldStatic, Params))
        {
            ClearAerialStateAndRestoreGround();
            LandRecoveryTimer = 0.40f;
            CurrentMoveState = EBharatMoveState::Land;
        }
    }
}

float ABharatCharacter::GetAltitudeAboveGround() const
{
    if (!GetWorld()) return -1.f;
    const FVector Start = GetActorLocation();
    const FVector End = Start - FVector(0.f, 0.f, 100000.f);
    FHitResult Hit;
    FCollisionQueryParams Params;
    Params.AddIgnoredActor(this);
    if (GetWorld()->LineTraceSingleByChannel(Hit, Start, End, ECC_WorldStatic, Params))
    {
        return FMath::Max(0.f, Start.Z - Hit.ImpactPoint.Z - GetCapsuleComponent()->GetScaledCapsuleHalfHeight());
    }
    return FMath::Max(0.f, Start.Z);
}

void ABharatCharacter::CheckFallThroughWorldSafety()
{
    if (GetActorLocation().Z < WorldMinSafeZ)
    {
        UE_LOG(LogBharat, Warning, TEXT("Fall-through safety triggered on %s at Z=%.1f — rescuing to %s"),
            *GetName(), GetActorLocation().Z, *LastSafeGroundedLocation.ToString());
        ClearAerialStateAndRestoreGround();
        SetActorLocation(LastSafeGroundedLocation + FVector(0.f, 0.f, 60.f), false, nullptr, ETeleportType::TeleportPhysics);
        if (UCharacterMovementComponent* CMC = GetCharacterMovement())
        {
            CMC->StopMovementImmediately();
        }
    }
}

EBharatSurfaceType ABharatCharacter::DetectSurfaceType() const
{
    if (GetCharacterMovement() && GetCharacterMovement()->IsSwimming())
    {
        return EBharatSurfaceType::Water;
    }
    if (!GetWorld()) return EBharatSurfaceType::Stone;

    const FVector Start = GetActorLocation();
    const FVector End = Start - FVector(0.f, 0.f, GetCapsuleComponent()->GetScaledCapsuleHalfHeight() + 35.f);
    FHitResult Hit;
    FCollisionQueryParams Params;
    Params.bReturnPhysicalMaterial = true;
    Params.AddIgnoredActor(this);

    if (GetWorld()->LineTraceSingleByChannel(Hit, Start, End, ECC_WorldStatic, Params))
    {
        if (const UPhysicalMaterial* PhysMat = Hit.PhysMaterial.Get())
        {
            const FString MatName = PhysMat->GetName().ToLower();
            if (MatName.Contains(TEXT("water"))) return EBharatSurfaceType::Water;
            if (MatName.Contains(TEXT("wood")) || MatName.Contains(TEXT("teak"))) return EBharatSurfaceType::Wood;
            if (MatName.Contains(TEXT("asphalt")) || MatName.Contains(TEXT("road"))) return EBharatSurfaceType::Asphalt;
            if (MatName.Contains(TEXT("grass")) || MatName.Contains(TEXT("soil"))) return EBharatSurfaceType::Grass;
            if (MatName.Contains(TEXT("sand")) || MatName.Contains(TEXT("ghat"))) return EBharatSurfaceType::Sand;
            if (MatName.Contains(TEXT("metal")) || MatName.Contains(TEXT("rail"))) return EBharatSurfaceType::Metal;
        }
        if (Hit.GetActor())
        {
            const FString ActorName = Hit.GetActor()->GetName().ToLower();
            if (ActorName.Contains(TEXT("road")) || ActorName.Contains(TEXT("asphalt"))) return EBharatSurfaceType::Asphalt;
            if (ActorName.Contains(TEXT("grass")) || ActorName.Contains(TEXT("field"))) return EBharatSurfaceType::Grass;
            if (ActorName.Contains(TEXT("sand")) || ActorName.Contains(TEXT("bank"))) return EBharatSurfaceType::Sand;
            if (ActorName.Contains(TEXT("rail")) || ActorName.Contains(TEXT("metal"))) return EBharatSurfaceType::Metal;
            if (ActorName.Contains(TEXT("wood")) || ActorName.Contains(TEXT("boat"))) return EBharatSurfaceType::Wood;
        }
    }
    return EBharatSurfaceType::Stone;
}

bool ABharatCharacter::IsCapsuleClearAt(const FVector& Location) const
{
    if (!GetWorld() || !GetCapsuleComponent()) return false;
    const float Radius = FMath::Max(16.f, GetCapsuleComponent()->GetScaledCapsuleRadius() - 4.f);
    const float HalfHeight = FMath::Max(40.f, GetCapsuleComponent()->GetScaledCapsuleHalfHeight() - 4.f);
    const FCollisionShape Shape = FCollisionShape::MakeCapsule(Radius, HalfHeight);
    FCollisionQueryParams Params;
    Params.AddIgnoredActor(this);
    return !GetWorld()->OverlapBlockingTestByChannel(Location, FQuat::Identity, ECC_Pawn, Shape, Params);
}

bool ABharatCharacter::ComputeValidatedVaultTarget(FVector& OutTargetLocation, FName& OutActionLabel) const
{
    if (!GetWorld() || bInAircraftEntry || bIsSkydiving || bIsParachuting)
    {
        return false;
    }

    FCollisionObjectQueryParams ObjParams;
    ObjParams.AddObjectTypesToQuery(ECC_WorldStatic);
    ObjParams.AddObjectTypesToQuery(ECC_WorldDynamic);

    FCollisionQueryParams Params;
    Params.AddIgnoredActor(this);

    const FVector Start = GetActorLocation() + FVector(0.f, 0.f, 20.f);
    const FVector End = Start + GetActorForwardVector() * VaultTraceDistance;
    FHitResult WallHit;
    if (!GetWorld()->LineTraceSingleByObjectType(WallHit, Start, End, ObjParams, Params))
    {
        return false;
    }

    // Reject floors and ceilings — only vault/climb reasonably vertical faces.
    if (WallHit.ImpactNormal.Z > 0.55f || WallHit.ImpactNormal.Z < -0.25f)
    {
        return false;
    }

    const FVector TopTraceStart = WallHit.ImpactPoint + GetActorForwardVector() * 48.f + FVector(0.f, 0.f, ClimbMaxHeightCm);
    const FVector TopTraceEnd = TopTraceStart - FVector(0.f, 0.f, ClimbMaxHeightCm + 80.f);
    FHitResult LedgeHit;
    if (!GetWorld()->LineTraceSingleByObjectType(LedgeHit, TopTraceStart, TopTraceEnd, ObjParams, Params))
    {
        return false;
    }

    // Top landing surface must be reasonably flat/walkable.
    if (LedgeHit.ImpactNormal.Z < 0.65f)
    {
        return false;
    }

    const float HalfHeight = GetCapsuleComponent()->GetScaledCapsuleHalfHeight();
    const float FeetZ = GetActorLocation().Z - HalfHeight;
    const float DeltaHeight = LedgeHit.ImpactPoint.Z - FeetZ;

    if (DeltaHeight > 50.f && DeltaHeight <= 135.f)
    {
        OutActionLabel = TEXT("VAULT");
    }
    else if (DeltaHeight > 135.f && DeltaHeight <= ClimbMaxHeightCm)
    {
        OutActionLabel = TEXT("CLIMB");
    }
    else
    {
        return false;
    }

    const FVector CandidateTarget = LedgeHit.ImpactPoint + FVector(0.f, 0.f, HalfHeight + 8.f);
    if (!IsCapsuleClearAt(CandidateTarget))
    {
        return false;
    }

    OutTargetLocation = CandidateTarget;
    return true;
}

bool ABharatCharacter::CanVaultOrClimb(FName& OutActionLabel) const
{
    FVector UnusedTarget;
    return ComputeValidatedVaultTarget(UnusedTarget, OutActionLabel);
}

void ABharatCharacter::TryVaultOrClimb()
{
    FVector TargetLoc;
    FName ActionLabel;
    if (!ComputeValidatedVaultTarget(TargetLoc, ActionLabel))
    {
        return;
    }

    const bool bIsClimb = (ActionLabel == TEXT("CLIMB"));
    VaultTargetLocation = TargetLoc;
    VaultTimeRemaining = bIsClimb ? 0.45f : 0.28f;
    GetCharacterMovement()->SetMovementMode(MOVE_Flying);
    CurrentMoveState = bIsClimb ? EBharatMoveState::Climb : EBharatMoveState::Vault;

    if (IsLocallyControlled() && !HasAuthority())
    {
        ServerRequestVaultOrClimb(TargetLoc, bIsClimb);
    }
}

void ABharatCharacter::PlayEmote(FName EmoteId)
{
    if (!GetCharacterMovement()->IsMovingOnGround() || EmoteId.IsNone() || bInAircraftEntry)
    {
        return;
    }
    ActiveEmoteId = EmoteId;
    EmoteTimeRemaining = 2.4f;
    CurrentMoveState = EBharatMoveState::Emote;
    if (IsLocallyControlled() && !HasAuthority())
    {
        ServerSetMoveState(CurrentMoveState, ActiveEmoteId);
    }
}

void ABharatCharacter::StopEmote()
{
    ActiveEmoteId = NAME_None;
    EmoteTimeRemaining = 0.f;
}

void ABharatCharacter::SetFavoriteEmote(FName EmoteId)
{
    if (!EmoteId.IsNone())
    {
        FavoriteEmoteId = EmoteId;
    }
}

void ABharatCharacter::ApplyCustomization(FName OutfitId, FName HeadgearId, FLinearColor AccentColor)
{
    EquippedOutfitId = OutfitId;
    EquippedHeadgearId = HeadgearId;
    EquippedAccentColor = AccentColor;
    ApplyAccentMaterialParameters();

    if (IsLocallyControlled() && !HasAuthority())
    {
        ServerApplyCustomization(OutfitId, HeadgearId, AccentColor);
    }
    UE_LOG(LogBharat, Log, TEXT("Applied customization Outfit=%s Headgear=%s Accent=%s"),
        *OutfitId.ToString(), *HeadgearId.ToString(), *AccentColor.ToString());
}

void ABharatCharacter::ApplyAccentMaterialParameters()
{
    USkeletalMeshComponent* SkelMesh = GetMesh();
    if (!SkelMesh || !SkelMesh->GetSkeletalMeshAsset())
    {
        return;
    }
    const int32 MatCount = SkelMesh->GetNumMaterials();
    for (int32 i = 0; i < MatCount; ++i)
    {
        if (UMaterialInstanceDynamic* MID = SkelMesh->CreateAndSetMaterialInstanceDynamic(i))
        {
            MID->SetVectorParameterValue(TEXT("AccentColor"), EquippedAccentColor);
        }
    }
}

void ABharatCharacter::UpdateStamina(float DeltaTime)
{
    const float Speed = GetVelocity().Size2D();
    if (bWantsSprint && !bSprintExhausted && Speed > RunSpeed * 0.9f && !bIsCrouched && GetCharacterMovement()->IsMovingOnGround())
    {
        Stamina = FMath::Clamp(Stamina - DeltaTime * 0.16f, 0.f, 1.f);
        if (Stamina <= 0.02f)
        {
            bSprintExhausted = true;
            ApplySprintSpeed();
        }
    }
    else
    {
        Stamina = FMath::Clamp(Stamina + DeltaTime * 0.22f, 0.f, 1.f);
        if (bSprintExhausted && Stamina >= 0.20f)
        {
            bSprintExhausted = false;
            ApplySprintSpeed();
        }
    }
}

void ABharatCharacter::UpdateMoveState(float DeltaTime)
{
    const EBharatMoveState OldState = CurrentMoveState;
    const float Speed = GetVelocity().Size2D();
    const float VerticalVel = GetVelocity().Z;
    const float YawRate = FMath::Abs(FMath::FindDeltaAngleDegrees(PreviousYaw, GetActorRotation().Yaw)) / FMath::Max(DeltaTime, 0.001f);
    bTurningInPlace = (Speed <= 25.f && YawRate > 65.f && !bInAircraftEntry);

    if (VaultTimeRemaining > 0.f)
    {
        // Keep Vault/Climb state active during interpolation.
    }
    else if (bInAircraftEntry || bIsSkydiving)
    {
        CurrentMoveState = EBharatMoveState::Skydive;
    }
    else if (bIsParachuting)
    {
        CurrentMoveState = EBharatMoveState::Parachute;
    }
    else if (ActiveEmoteId != NAME_None)
    {
        CurrentMoveState = EBharatMoveState::Emote;
    }
    else if (GetCharacterMovement()->IsSwimming())
    {
        CurrentMoveState = EBharatMoveState::Swim;
    }
    else if (GetCharacterMovement()->IsFalling())
    {
        CurrentMoveState = (VerticalVel > 40.f) ? EBharatMoveState::Jump : EBharatMoveState::Fall;
    }
    else if (SlideTimeRemaining > 0.f)
    {
        CurrentMoveState = EBharatMoveState::Slide;
    }
    else if (LandRecoveryTimer > 0.f && Speed < 120.f)
    {
        CurrentMoveState = EBharatMoveState::Land;
    }
    else if (bIsCrouched)
    {
        CurrentMoveState = EBharatMoveState::Crouch;
    }
    else if (Speed > RunSpeed * 1.15f)
    {
        CurrentMoveState = EBharatMoveState::Sprint;
    }
    else if (Speed > WalkSpeed * 1.15f)
    {
        CurrentMoveState = EBharatMoveState::Run;
    }
    else if (Speed > 25.f)
    {
        CurrentMoveState = EBharatMoveState::Walk;
    }
    else if (bTurningInPlace)
    {
        CurrentMoveState = EBharatMoveState::Turn;
    }
    else
    {
        CurrentMoveState = EBharatMoveState::Idle;
    }

    if (OldState != CurrentMoveState && IsLocallyControlled() && !HasAuthority())
    {
        ServerSetMoveState(CurrentMoveState, ActiveEmoteId);
    }
}

void ABharatCharacter::UpdateCameraFOV(float DeltaTime)
{
    if (!FollowCamera) return;
    float TargetFOV = DefaultCameraFOV;
    if (bIsSkydiving || bInAircraftEntry)
    {
        TargetFOV = SkydiveCameraFOV;
    }
    else if (CurrentMoveState == EBharatMoveState::Slide)
    {
        TargetFOV = SlideCameraFOV;
    }
    else if (CurrentMoveState == EBharatMoveState::Sprint || bIsParachuting)
    {
        TargetFOV = SprintCameraFOV;
    }
    FollowCamera->SetFieldOfView(FMath::FInterpTo(FollowCamera->FieldOfView, TargetFOV, DeltaTime, 8.f));
}

void ABharatCharacter::OnRep_MoveState()
{
    // Triggers AnimInstance transition hooks cleanly on simulated proxies.
}

void ABharatCharacter::OnRep_Sprinting()
{
    ApplySprintSpeed();
}

void ABharatCharacter::OnRep_AerialState()
{
    if (bIsSkydiving || bIsParachuting)
    {
        ApplyAerialMovementTuning();
    }
    else if (!bInAircraftEntry)
    {
        ClearAerialStateAndRestoreGround();
    }
}

void ABharatCharacter::OnRep_Customization()
{
    ApplyAccentMaterialParameters();
}

void ABharatCharacter::ServerSetMoveState_Implementation(EBharatMoveState NewState, FName EmoteId)
{
    const uint8 RawState = static_cast<uint8>(NewState);
    if (RawState > static_cast<uint8>(EBharatMoveState::Emote))
    {
        UE_LOG(LogBharatNet, Warning, TEXT("Rejected invalid MoveState RPC value=%d on %s"), RawState, *GetName());
        return;
    }
    // Reject spoofed aerial transitions through generic state RPC.
    if ((NewState == EBharatMoveState::Skydive && !bIsSkydiving && !bInAircraftEntry) ||
        (NewState == EBharatMoveState::Parachute && !bIsParachuting))
    {
        UE_LOG(LogBharatNet, Warning, TEXT("Rejected unauthorized aerial MoveState RPC=%d on %s"), RawState, *GetName());
        return;
    }
    CurrentMoveState = NewState;
    ActiveEmoteId = (NewState == EBharatMoveState::Emote) ? EmoteId : NAME_None;
}

void ABharatCharacter::ServerSetSprinting_Implementation(bool bSprintRequested)
{
    bWantsSprint = bSprintRequested && !bSprintExhausted && !bInAircraftEntry && !bIsSkydiving && !bIsParachuting;
    ApplySprintSpeed();
}

void ABharatCharacter::ServerRequestVaultOrClimb_Implementation(FVector_NetQuantize ExpectedTargetLocation, bool bIsClimb)
{
    FVector ServerTarget;
    FName ActionLabel;
    if (!ComputeValidatedVaultTarget(ServerTarget, ActionLabel))
    {
        UE_LOG(LogBharatNet, Warning, TEXT("Server rejected unvalidated vault/climb on %s"), *GetName());
        return;
    }
    const float DriftCm = FVector::Dist(ServerTarget, FVector(ExpectedTargetLocation));
    if (DriftCm > 180.f)
    {
        UE_LOG(LogBharatNet, Warning, TEXT("Server corrected vault/climb drift=%.1fcm on %s"), DriftCm, *GetName());
    }
    VaultTargetLocation = ServerTarget;
    VaultTimeRemaining = bIsClimb ? 0.45f : 0.28f;
    GetCharacterMovement()->SetMovementMode(MOVE_Flying);
    CurrentMoveState = bIsClimb ? EBharatMoveState::Climb : EBharatMoveState::Vault;
}

void ABharatCharacter::ServerExitAircraftAndSkydive_Implementation()
{
    if (!bInAircraftEntry)
    {
        UE_LOG(LogBharatNet, Warning, TEXT("Rejected ServerExitAircraftAndSkydive while not in aircraft on %s"), *GetName());
        return;
    }
    bInAircraftEntry = false;
    bIsSkydiving = true;
    bIsParachuting = false;
    ApplyAerialMovementTuning();
    CurrentMoveState = EBharatMoveState::Skydive;
}

void ABharatCharacter::ServerDeployParachute_Implementation()
{
    if (bIsParachuting || (!bIsSkydiving && GetAltitudeAboveGround() < 450.f))
    {
        return;
    }
    bInAircraftEntry = false;
    bIsSkydiving = false;
    bIsParachuting = true;
    ApplyAerialMovementTuning();
    CurrentMoveState = EBharatMoveState::Parachute;
}

void ABharatCharacter::ServerApplyCustomization_Implementation(FName OutfitId, FName HeadgearId, FLinearColor AccentColor)
{
    EquippedOutfitId = OutfitId;
    EquippedHeadgearId = HeadgearId;
    EquippedAccentColor = AccentColor;
    ApplyAccentMaterialParameters();
}

void ABharatCharacter::GetLifetimeReplicatedProps(TArray<FLifetimeProperty>& OutLifetimeProps) const
{
    Super::GetLifetimeReplicatedProps(OutLifetimeProps);
    DOREPLIFETIME(ABharatCharacter, CurrentMoveState);
    DOREPLIFETIME(ABharatCharacter, ActiveEmoteId);
    DOREPLIFETIME(ABharatCharacter, bWantsSprint);
    DOREPLIFETIME(ABharatCharacter, bInAircraftEntry);
    DOREPLIFETIME(ABharatCharacter, bIsSkydiving);
    DOREPLIFETIME(ABharatCharacter, bIsParachuting);
    DOREPLIFETIME(ABharatCharacter, EquippedOutfitId);
    DOREPLIFETIME(ABharatCharacter, EquippedHeadgearId);
    DOREPLIFETIME(ABharatCharacter, EquippedAccentColor);
}
