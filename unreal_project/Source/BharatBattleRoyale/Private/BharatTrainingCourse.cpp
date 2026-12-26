#include "BharatTrainingCourse.h"
#include "BharatCharacter.h"
#include "BharatGameInstance.h"
#include "BharatSaveGame.h"
#include "Components/SphereComponent.h"
#include "Components/StaticMeshComponent.h"
#include "Engine/World.h"
#include "Kismet/GameplayStatics.h"

ABharatTrainingCheckpoint::ABharatTrainingCheckpoint()
{
    PrimaryActorTick.bCanEverTick = false;

    TriggerSphere = CreateDefaultSubobject<USphereComponent>(TEXT("TriggerSphere"));
    TriggerSphere->InitSphereRadius(240.f);
    TriggerSphere->SetCollisionProfileName(TEXT("OverlapAllDynamic"));
    RootComponent = TriggerSphere;

    BeaconMesh = CreateDefaultSubobject<UStaticMeshComponent>(TEXT("BeaconMesh"));
    BeaconMesh->SetupAttachment(TriggerSphere);
    BeaconMesh->SetCollisionEnabled(ECollisionEnabled::NoCollision);

    TriggerSphere->OnComponentBeginOverlap.AddDynamic(this, &ABharatTrainingCheckpoint::OnCheckpointOverlap);
}

void ABharatTrainingCheckpoint::BeginPlay()
{
    Super::BeginPlay();

    if (!GetWorld()) return;

    TArray<AActor*> Managers;
    UGameplayStatics::GetAllActorsOfClass(GetWorld(), ABharatTrainingCourseManager::StaticClass(), Managers);
    for (AActor* MgrActor : Managers)
    {
        if (ABharatTrainingCourseManager* Mgr = Cast<ABharatTrainingCourseManager>(MgrActor))
        {
            if (Mgr->ActiveCourseId == CourseId)
            {
                CachedManager = Mgr;
                break;
            }
        }
    }
}

void ABharatTrainingCheckpoint::OnCheckpointOverlap(UPrimitiveComponent* OverlappedComp, AActor* OtherActor,
    UPrimitiveComponent* OtherComp, int32 OtherBodyIndex, bool bFromSweep, const FHitResult& SweepResult)
{
    if (!Cast<ABharatCharacter>(OtherActor) || !GetWorld()) return;

    if (!CachedManager.IsValid())
    {
        TArray<AActor*> Managers;
        UGameplayStatics::GetAllActorsOfClass(GetWorld(), ABharatTrainingCourseManager::StaticClass(), Managers);
        for (AActor* MgrActor : Managers)
        {
            if (ABharatTrainingCourseManager* Mgr = Cast<ABharatTrainingCourseManager>(MgrActor))
            {
                if (Mgr->ActiveCourseId == CourseId)
                {
                    CachedManager = Mgr;
                    break;
                }
            }
        }
    }

    if (CachedManager.IsValid())
    {
        CachedManager->RegisterCheckpointHit(CheckpointIndex, CourseId);
    }
}

ABharatTrainingCourseManager::ABharatTrainingCourseManager()
{
    PrimaryActorTick.bCanEverTick = true;
}

void ABharatTrainingCourseManager::Tick(float DeltaTime)
{
    Super::Tick(DeltaTime);
    if (bCourseRunning && !bCourseCompleted)
    {
        ElapsedSeconds += DeltaTime;
    }
}

EBharatTrainingMedal ABharatTrainingCourseManager::ComputeTrainingMedal(float ElapsedSec, float ParTimeSec)
{
    const float SafePar = FMath::Max(1.f, ParTimeSec);
    if (ElapsedSec <= 0.f)
    {
        return EBharatTrainingMedal::Finisher;
    }
    if (ElapsedSec <= SafePar)
    {
        return EBharatTrainingMedal::Gold;
    }
    if (ElapsedSec <= SafePar * 1.25f)
    {
        return EBharatTrainingMedal::Silver;
    }
    if (ElapsedSec <= SafePar * 1.60f)
    {
        return EBharatTrainingMedal::Bronze;
    }
    return EBharatTrainingMedal::Finisher;
}

void ABharatTrainingCourseManager::StartCourse(FName InCourseId, int32 TotalCheckpoints)
{
    ActiveCourseId = InCourseId;
    RequiredCheckpoints = FMath::Max(1, TotalCheckpoints);
    ActiveCheckpointIndex = 0;
    ElapsedSeconds = 0.f;
    bCourseRunning = true;
    bCourseCompleted = false;
    LastEarnedMedal = EBharatTrainingMedal::Finisher;
}

void ABharatTrainingCourseManager::ResetCourse()
{
    ActiveCheckpointIndex = 0;
    ElapsedSeconds = 0.f;
    bCourseRunning = false;
    bCourseCompleted = false;
    LastEarnedMedal = EBharatTrainingMedal::Finisher;

    if (UWorld* World = GetWorld())
    {
        if (APawn* PlayerPawn = UGameplayStatics::GetPlayerPawn(World, 0))
        {
            PlayerPawn->SetActorTransform(ResetSpawnTransform, false, nullptr, ETeleportType::TeleportPhysics);
        }
    }
}

void ABharatTrainingCourseManager::RegisterCheckpointHit(int32 Index, FName InCourseId)
{
    if (bCourseCompleted || InCourseId != ActiveCourseId || Index != ActiveCheckpointIndex)
    {
        return;
    }

    if (!bCourseRunning)
    {
        bCourseRunning = true;
    }

    OnCheckpointReached.Broadcast(Index, ElapsedSeconds);
    ActiveCheckpointIndex++;

    if (ActiveCheckpointIndex >= RequiredCheckpoints)
    {
        bCourseCompleted = true;
        bCourseRunning = false;
        LastEarnedMedal = ComputeTrainingMedal(ElapsedSeconds, ParTimeSeconds);

        if (GetWorld())
        {
            if (UBharatGameInstance* GI = GetGameInstance<UBharatGameInstance>())
            {
                if (UBharatSaveGame* Save = GI->GetSaveData())
                {
                    const float* ExistingBest = Save->CoursePersonalBests.Find(ActiveCourseId);
                    if (!ExistingBest || ElapsedSeconds < *ExistingBest)
                    {
                        Save->CoursePersonalBests.Add(ActiveCourseId, ElapsedSeconds);
                    }
                    if (Save->PersonalBestSeconds < 0.f || ElapsedSeconds < Save->PersonalBestSeconds)
                    {
                        Save->PersonalBestSeconds = ElapsedSeconds;
                    }
                    Save->CompletedRuns++;
                    GI->PersistSave();
                }
            }
        }
        OnCourseFinished.Broadcast(ActiveCourseId, ElapsedSeconds, LastEarnedMedal);
    }
}
