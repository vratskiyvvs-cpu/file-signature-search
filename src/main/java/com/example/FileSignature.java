package com.example;

//import org.apache.logging.log4j.LogManager;
//import org.apache.logging.log4j.Logger;

import java.io.Serializable;

/**
 * Класс, представляющий файл с сигнатурой.
 * Содержит имя файла, его сигнатуру и расширение.
 * Используется для сериализации данных файла.
 */
public class FileSignature implements Serializable {
    private static final long serialVersionUID = 1L;

    //private static final Logger logger = LogManager.getLogger(FileSignature.class);

    private String name;
    private byte[] signature;
    private String extension;

    /**
     * Конструктор для создания объекта FileSignature.
     *
     * @param name      имя файла
     * @param signature сигнатура файла
     * @param extension расширение файла
     */
    public FileSignature(String name, byte[] signature, String extension) {
        this.name = name;
        this.signature = signature;
        this.extension = extension;
        //logger.info("Создан новый объект FileSignature: name={}, extension={}", name, extension);
    }

    /**
     * Получить имя файла.
     *
     * @return имя файла
     */
    public String getName() {
        //logger.debug("Вызван метод getName() для объекта FileSignature");
        return name;
    }

    /**
     * Получить сигнатуру файла.
     *
     * @return сигнатура файла
     */
    public byte[] getSignature() {
        //logger.debug("Вызван метод getSignature() для объекта FileSignature");
        return signature;
    }

    /**
     * Получить расширение файла.
     *
     * @return расширение файла
     */
    public String getExtension() {
        //logger.debug("Вызван метод getExtension() для объекта FileSignature");
        return extension;
    }
}
