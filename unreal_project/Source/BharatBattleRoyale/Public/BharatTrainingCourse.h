#pragma once

#include "CoreMinimal.h"
#include "GameFramework/Actor.h"
#include "BharatTypes.h"
#include "BharatTrainingCourse.generated.h"

class USphereComponent;
class UStaticMeshComponent;
class ABharatTrainingCourseManager;

DECLARE_DYNAMIC_MULTICAST_DELEGATE_TwoParams(FOnBharatCheckpointReached, int32, CheckpointIndex, float, ElapsedSeconds);
DECLARE_DYNAMIC_MULTICAST_DELEGATE_ThreeParams(FOnBharatCourseFinished, FName, CourseId, float, TotalTimeSeconds, EBharatTrainingMedal, Medal);

UCLASS(Blueprintable)
class BHARATBATTLEROYALE_API ABharatTrainingCheckpoint : public AActor
{
    GENERATED_BODY()

public:
    ABharatTrainingCheckpoint();

    virtual void BeginPlay() override;

    UPROPERTY(EditAnywhere, BlueprintReadWrite, Category="Training")
    int32 CheckpointIndex = 0;

    UPROPERTY(EditAnywhere, BlueprintReadWrite, Category="Training")
    FText TutorialPrompt;

    UPROPERTY(EditAnywhere, BlueprintReadWrite, Category="Training")
    FName CourseId = TEXT("FullParkour");

protected:
    UPROPERTY(VisibleAnywhere, BlueprintReadOnly, Category="Components")
    TObjectPtr<USphereComponent> TriggerSphere;

    UPROPERTY(VisibleAnywhere, BlueprintReadOnly, Category="Components")
    TObjectPtr<UStaticMeshComponent> BeaconMesh;

    UPROPERTY()
    TWeakObjectPtr<ABharatTrainingCourseManager> CachedManager;

    UFUNCTION()
    void OnCheckpointOverlap(UPrimitiveComponent* OverlappedComp, AActor* OtherActor,
        UPrimitiveComponent* OtherComp, int32 OtherBodyIndex, bool bFromSweep, const FHitResult& SweepResult);
};

UCLASS(Blueprintable)
class BHARATBATTLEROYALE_API ABharatTrainingCourseManager : public AActor
{
    GENERATED_BODY()

public:
    ABharatTrainingCourseManager();

    virtual void Tick(float DeltaTime) override;

    UFUNCTION(BlueprintCallable, Category="Bharat|Training")
    void StartCourse(FName InCourseId, int32 TotalCheckpoints);

    UFUNCTION(BlueprintCallable, Category="Bharat|Training")
    void ResetCourse();

    UFUNCTION(BlueprintCallable, Category="Bharat|Training")
    void RegisterCheckpointHit(int32 Index, FName InCourseId);

    UFUNCTION(BlueprintPure, Category="Bharat|Training")
    static EBharatTrainingMedal ComputeTrainingMedal(float ElapsedSec, float ParTimeSec);

    UFUNCTION(BlueprintPure, Category="Bharat|Training")
    EBharatTrainingMedal GetLastEarnedMedal() const { return LastEarnedMedal; }

    UFUNCTION(BlueprintPure, Category="Bharat|Training")
    int32 GetActiveCheckpointIndex() const { return ActiveCheckpointIndex; }

    UFUNCTION(BlueprintPure, Category="Bharat|Training")
    float GetElapsedSeconds() const { return ElapsedSeconds; }

    UFUNCTION(BlueprintPure, Category="Bharat|Training")
    bool IsCourseCompleted() const { return bCourseCompleted; }

    UPROPERTY(BlueprintAssignable, Category="Bharat|Training")
    FOnBharatCheckpointReached OnCheckpointReached;

    UPROPERTY(BlueprintAssignable, Category="Bharat|Training")
    FOnBharatCourseFinished OnCourseFinished;

    UPROPERTY(EditAnywhere, BlueprintReadWrite, Category="Bharat|Training")
    FName ActiveCourseId = TEXT("FullParkour");

    UPROPERTY(EditAnywhere, BlueprintReadWrite, Category="Bharat|Training")
    int32 RequiredCheckpoints = 6;

    UPROPERTY(EditAnywhere, BlueprintReadWrite, Category="Bharat|Training")
    float ParTimeSeconds = 30.f;

    UPROPERTY(EditAnywhere, BlueprintReadWrite, Category="Bharat|Training")
    FTransform ResetSpawnTransform = FTransform::Identity;

protected:
    int32 ActiveCheckpointIndex = 0;
    float ElapsedSeconds = 0.f;
    bool bCourseRunning = false;
    bool bCourseCompleted = false;
    EBharatTrainingMedal LastEarnedMedal = EBharatTrainingMedal::Finisher;
};
