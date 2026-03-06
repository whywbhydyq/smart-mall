package com.smartmall.common;

import lombok.Data;

/**
 * 统一API响应格式
 *
 * 所有接口都返回这个格式，前端只需要判断 code 是否为 200
 *
 * 格式示例：
 * 成功：{"code": 200, "message": "操作成功", "data": {具体数据}}
 * 失败：{"code": 400, "message": "用户名已存在", "data": null}
 *
 * @param <T> data字段的类型，可以是任意类型（商品对象、列表、字符串等）
 */
@Data   // Lombok注解：自动生成getter、setter、toString等方法
public class Result<T> {

    private int code;        // 状态码：200成功，400客户端错误，401未登录，500服务器错误
    private String message;  // 提示信息
    private T data;          // 返回的数据

    // ========== 下面是静态工厂方法，方便在Controller中快速创建响应 ==========

    /**
     * 成功响应（带数据）
     * 用法：return Result.success(商品列表);
     */
    public static <T> Result<T> success(T data) {
        Result<T> result = new Result<>();
        result.setCode(200);
        result.setMessage("操作成功");
        result.setData(data);
        return result;
    }

    /**
     * 成功响应（不带数据）
     * 用法：return Result.success();
     */
    public static <T> Result<T> success() {
        return success(null);
    }

    /**
     * 失败响应
     * 用法：return Result.error(400, "用户名已存在");
     */
    public static <T> Result<T> error(int code, String message) {
        Result<T> result = new Result<>();
        result.setCode(code);
        result.setMessage(message);
        result.setData(null);
        return result;
    }

    /**
     * 失败响应（默认400）
     * 用法：return Result.error("参数错误");
     */
    public static <T> Result<T> error(String message) {
        return error(400, message);
    }
}