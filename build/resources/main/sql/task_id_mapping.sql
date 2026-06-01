-- 在映射库中执行（与源任务库 TASK 分开）
IF NOT EXISTS (
    SELECT 1 FROM sys.tables WHERE name = 'TaskIdMapping' AND schema_id = SCHEMA_ID('dbo')
)
BEGIN
    CREATE TABLE dbo.TaskIdMapping (
        OldTaskId NVARCHAR(64)  NOT NULL,
        NewTaskId NVARCHAR(64)  NOT NULL,
        Remark      NVARCHAR(500) NULL
    );
END;
