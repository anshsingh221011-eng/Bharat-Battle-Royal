#include "BharatModularBuilding.h"
#include "BharatAudioSubsystem.h"
#include "BharatBattleRoyale.h"
#include "BharatCharacter.h"
#include "Components/BoxComponent.h"
#include "Components/SceneComponent.h"
#include "Components/StaticMeshComponent.h"
#include "Engine/DataTable.h"
#include "Engine/GameInstance.h"
#include "Engine/StaticMesh.h"
#include "PhysicsEngine/BodySetup.h"

ABharatModularBuilding::ABharatModularBuilding()
{
    PrimaryActorTick.bCanEverTick = false;

    SceneRoot = CreateDefaultSubobject<USceneComponent>(TEXT("SceneRoot"));
    RootComponent = SceneRoot;

    ExteriorShellMesh = CreateDefaultSubobject<UStaticMeshComponent>(TEXT("ExteriorShell"));
    ExteriorShellMesh->SetupAttachment(SceneRoot);
    ExteriorShellMesh->SetCollisionProfileName(TEXT("BlockAll"));

    RoofMesh = CreateDefaultSubobject<UStaticMeshComponent>(TEXT("Roof"));
    RoofMesh->SetupAttachment(SceneRoot);
    RoofMesh->SetCollisionProfileName(TEXT("BlockAll"));

    StaircaseMesh = CreateDefaultSubobject<UStaticMeshComponent>(TEXT("Staircase"));
    StaircaseMesh->SetupAttachment(SceneRoot);
    StaircaseMesh->SetCollisionProfileName(TEXT("BlockAll"));

    DoorMesh = CreateDefaultSubobject<UStaticMeshComponent>(TEXT("Door"));
    DoorMesh->SetupAttachment(SceneRoot);
    DoorMesh->SetCollisionProfileName(TEXT("BlockAll"));

    BalconyMesh = CreateDefaultSubobject<UStaticMeshComponent>(TEXT("Balcony"));
    BalconyMesh->SetupAttachment(SceneRoot);
    BalconyMesh->SetCollisionProfileName(TEXT("BlockAll"));

    WaterTankMesh = CreateDefaultSubobject<UStaticMeshComponent>(TEXT("RooftopWaterTank"));
    WaterTankMesh->SetupAttachment(SceneRoot);
    WaterTankMesh->SetCollisionProfileName(TEXT("BlockAll"));

    InteriorVolumeTrigger = CreateDefaultSubobject<UBoxComponent>(TEXT("InteriorVolume"));
    InteriorVolumeTrigger->SetupAttachment(SceneRoot);
    InteriorVolumeTrigger->SetBoxExtent(FVector(350.f, 350.f, 180.f));
    InteriorVolumeTrigger->SetCollisionProfileName(TEXT("OverlapAllDynamic"));
    InteriorVolumeTrigger->SetGenerateOverlapEvents(true);
}

void ABharatModularBuilding::BeginPlay()
{
    Super::BeginPlay();

    if (DoorMesh && !bCapturedClosedDoorRotation)
    {
        ClosedDoorRelativeRotation = DoorMesh->GetRelativeRotation();
        bCapturedClosedDoorRotation = true;
    }
    ApplyDoorState();

    if (InteriorVolumeTrigger)
    {
        InteriorVolumeTrigger->OnComponentBeginOverlap.AddDynamic(this, &ABharatModularBuilding::OnInteriorVolumeBeginOverlap);
        InteriorVolumeTrigger->OnComponentEndOverlap.AddDynamic(this, &ABharatModularBuilding::OnInteriorVolumeEndOverlap);
    }
}

void ABharatModularBuilding::OnConstruction(const FTransform& Transform)
{
    Super::OnConstruction(Transform);
    if (DoorMesh && !bCapturedClosedDoorRotation)
    {
        ClosedDoorRelativeRotation = DoorMesh->GetRelativeRotation();
        bCapturedClosedDoorRotation = true;
    }
    RebuildBuildingAndInterior();
    ApplyDoorState();
}

void ABharatModularBuilding::SetDoorOpen(bool bOpen)
{
    bDoorOpen = bOpen;
    ApplyDoorState();
}

void ABharatModularBuilding::ToggleDoor()
{
    SetDoorOpen(!bDoorOpen);
}

void ABharatModularBuilding::ApplyDoorState()
{
    if (!DoorMesh)
    {
        return;
    }
    if (bDoorOpen)
    {
        DoorMesh->SetCollisionEnabled(ECollisionEnabled::NoCollision);
        DoorMesh->SetRelativeRotation(ClosedDoorRelativeRotation + FRotator(0.f, DoorOpenYawDegrees, 0.f));
    }
    else
    {
        DoorMesh->SetCollisionProfileName(TEXT("BlockAll"));
        DoorMesh->SetCollisionEnabled(ECollisionEnabled::QueryAndPhysics);
        DoorMesh->SetRelativeRotation(ClosedDoorRelativeRotation);
    }
}

bool ABharatModularBuilding::ValidateBuildingCollision(TArray<FString>& OutIssues) const
{
    OutIssues.Empty();

    auto CheckComponent = [&OutIssues, this](const UStaticMeshComponent* Comp, const TCHAR* Label, bool bAllowOpenDoor)
    {
        if (!Comp) return;
        const UStaticMesh* Mesh = Comp->GetStaticMesh();
        if (!Mesh)
        {
            return;
        }
        const UBodySetup* Body = Mesh->GetBodySetup();
        if (!Body)
        {
            OutIssues.Add(FString::Printf(TEXT("%s:%s missing UBodySetup collision data"), *GetName(), Label));
            return;
        }
        const int32 SimpleCount = Body->AggGeom.GetElementCount();
        if (SimpleCount == 0 && Body->CollisionTraceFlag != ECollisionTraceFlag::CTF_UseComplexAsSimple)
        {
            OutIssues.Add(FString::Printf(TEXT("%s:%s has no simple collision primitives and is not UseComplexAsSimple"), *GetName(), Label));
        }
        if (!bAllowOpenDoor && Comp->GetCollisionEnabled() == ECollisionEnabled::NoCollision)
        {
            OutIssues.Add(FString::Printf(TEXT("%s:%s unexpectedly has NoCollision enabled"), *GetName(), Label));
        }
    };

    CheckComponent(ExteriorShellMesh, TEXT("ExteriorShell"), false);
    CheckComponent(RoofMesh, TEXT("Roof"), false);
    CheckComponent(StaircaseMesh, TEXT("Staircase"), false);
    CheckComponent(DoorMesh, TEXT("Door"), bDoorOpen);
    CheckComponent(BalconyMesh, TEXT("Balcony"), false);
    if (bHasAccessibleRooftop)
    {
        CheckComponent(WaterTankMesh, TEXT("RooftopWaterTank"), false);
    }

    for (const UStaticMeshComponent* Furn : SpawnedFurnitureComponents)
    {
        if (Furn)
        {
            CheckComponent(Furn, *Furn->GetName(), false);
        }
    }

    return OutIssues.Num() == 0;
}

void ABharatModularBuilding::OnInteriorVolumeBeginOverlap(UPrimitiveComponent* OverlappedComp, AActor* OtherActor,
    UPrimitiveComponent* OtherComp, int32 OtherBodyIndex, bool bFromSweep, const FHitResult& SweepResult)
{
    const ABharatCharacter* Char = Cast<ABharatCharacter>(OtherActor);
    if (!Char || !Char->IsLocallyControlled())
    {
        return;
    }
    if (UGameInstance* GI = GetGameInstance())
    {
        if (UBharatAudioSubsystem* Audio = GI->GetSubsystem<UBharatAudioSubsystem>())
        {
            Audio->SetInteriorReverbActive(true);
        }
    }
}

void ABharatModularBuilding::OnInteriorVolumeEndOverlap(UPrimitiveComponent* OverlappedComp, AActor* OtherActor,
    UPrimitiveComponent* OtherComp, int32 OtherBodyIndex)
{
    const ABharatCharacter* Char = Cast<ABharatCharacter>(OtherActor);
    if (!Char || !Char->IsLocallyControlled())
    {
        return;
    }
    if (UGameInstance* GI = GetGameInstance())
    {
        if (UBharatAudioSubsystem* Audio = GI->GetSubsystem<UBharatAudioSubsystem>())
        {
            Audio->SetInteriorReverbActive(false);
        }
    }
}

void ABharatModularBuilding::ClearGeneratedFurniture()
{
    for (UStaticMeshComponent* Comp : SpawnedFurnitureComponents)
    {
        if (Comp)
        {
            Comp->UnregisterComponent();
            Comp->DestroyComponent();
        }
    }
    SpawnedFurnitureComponents.Empty();
}

void ABharatModularBuilding::RebuildBuildingAndInterior()
{
    ClearGeneratedFurniture();

    if (WaterTankMesh)
    {
        WaterTankMesh->SetVisibility(bHasAccessibleRooftop);
        WaterTankMesh->SetCollisionEnabled(bHasAccessibleRooftop ? ECollisionEnabled::QueryAndPhysics : ECollisionEnabled::NoCollision);
    }

    if (!InteriorLayoutsTable || InteriorLayoutRowName.IsNone())
    {
        return;
    }

    const FBharatInteriorLayoutRow* Layout = InteriorLayoutsTable->FindRow<FBharatInteriorLayoutRow>(
        InteriorLayoutRowName, TEXT("BharatModularBuilding"));
    if (!Layout)
    {
        UE_LOG(LogBharatWorld, Warning, TEXT("Interior layout row '%s' not found on %s"),
            *InteriorLayoutRowName.ToString(), *GetName());
        return;
    }

    InteriorVolumeTrigger->SetBoxExtent(Layout->RoomDimensionsCm * 0.5f);
    const float CullDist = FMath::Min(InteriorCullDistanceCm, Layout->StreamingCullDistanceCm);

    int32 Index = 0;
    for (const FBharatFurniturePlacement& Item : Layout->FurnitureItems)
    {
        const TObjectPtr<UStaticMesh>* MeshPtr = AssetMeshLibrary.Find(Item.AssetKey);
        if (!MeshPtr || !(*MeshPtr))
        {
            // Do not silently claim missing assets exist; log clearly for artist import pass.
            UE_LOG(LogBharatWorld, Verbose, TEXT("Missing asset mesh for key '%s' in %s"),
                *Item.AssetKey.ToString(), *GetName());
            continue;
        }

        const FName CompName = MakeUniqueObjectName(this, UStaticMeshComponent::StaticClass(),
            FName(*FString::Printf(TEXT("Furniture_%s_%d"), *Item.AssetKey.ToString(), Index++)));
        UStaticMeshComponent* Comp = NewObject<UStaticMeshComponent>(this, CompName);
        if (!Comp) continue;

        Comp->CreationMethod = EComponentCreationMethod::UserConstructionScript;
        Comp->SetupAttachment(SceneRoot);
        Comp->SetStaticMesh(*MeshPtr);
        Comp->SetRelativeLocation(Item.LocalLocation);
        Comp->SetRelativeRotation(Item.LocalRotation);
        Comp->SetRelativeScale3D(Item.Scale);
        Comp->SetCollisionProfileName(TEXT("BlockAll"));
        Comp->SetCullDistance(CullDist);
        Comp->RegisterComponent();
        SpawnedFurnitureComponents.Add(Comp);
    }
}
