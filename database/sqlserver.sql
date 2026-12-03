USE master;
GO

IF DB_ID(N'evaluacion_practica_2') IS NULL
    CREATE DATABASE [evaluacion_practica_2];
GO

USE [evaluacion_practica_2];
GO

IF OBJECT_ID(N'dbo.libros', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.libros (
        id INT IDENTITY(1,1) NOT NULL CONSTRAINT PK_libros PRIMARY KEY,
        titulo NVARCHAR(100) NOT NULL,
        autor NVARCHAR(100) NOT NULL,
        isbn VARCHAR(13) NOT NULL CONSTRAINT UQ_libros_isbn UNIQUE,
        stock INT NOT NULL CONSTRAINT CK_libros_stock CHECK (stock >= 0),
        CONSTRAINT CK_libros_isbn CHECK (LEN(isbn) = 13 AND isbn NOT LIKE '%[^0-9]%')
    );
END;
GO
