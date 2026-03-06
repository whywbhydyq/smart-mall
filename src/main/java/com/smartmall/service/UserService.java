package com.smartmall.service;

import com.smartmall.dto.LoginDTO;
import com.smartmall.dto.RegisterDTO;
import com.smartmall.entity.User;

import java.util.Map;

/**
 * 用户业务接口
 *
 * 为什么要分 接口（Service）和 实现类（ServiceImpl）？
 *
 * 这是软件工程中的"面向接口编程"原则：
 * Controller 只依赖接口，不依赖具体实现。
 * 将来如果要换一种实现方式，只需要写一个新的 Impl 类，Controller 不用改。
 *
 * 类比你学过的知识：
 * 就像计算机组成原理中的"指令集架构（ISA）"，
 * ISA 是接口，CPU 的具体电路是实现。
 * 软件只需要面向 ISA 编程，不需要关心底层是 Intel 还是 AMD。
 */
public interface UserService {

    /**
     * 用户注册
     *
     * @param registerDTO 注册信息
     * @return 注册成功的用户对象
     */
    User register(RegisterDTO registerDTO);

    /**
     * 用户登录
     *
     * @param loginDTO 登录信息
     * @return 包含 token 和用户信息的 Map
     */
    Map<String, Object> login(LoginDTO loginDTO);

    /**
     * 根据ID获取用户信息
     *
     * @param userId 用户ID
     * @return 用户对象
     */
    User getUserById(Long userId);
}