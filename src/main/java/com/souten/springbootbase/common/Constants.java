package com.souten.springbootbase.common;

public interface Constants {

    String TOKEN = "token";

    String USER_DEFAULT_PASSWORD = "123";

    String IS_FOLDER = "是";

    String NOT_FOLDER = "否";

    String FILE_TYPE_FOLDER = "folder";

    String JWT_SECRET_BASE64 = System.getenv().getOrDefault("JWT_SECRET_BASE64", "Xj3t9G7kP2qR5sB8vF6cN2xZ5bK7dP0sQ2wE5rT7yU9i");

}
