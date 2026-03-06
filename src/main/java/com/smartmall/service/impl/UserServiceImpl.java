package com.smartmall.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.smartmall.dto.LoginDTO;
import com.smartmall.dto.RegisterDTO;
import com.smartmall.entity.User;
import com.smartmall.mapper.UserMapper;
import com.smartmall.service.UserService;
import com.smartmall.utils.JwtUtils;
import com.smartmall.utils.PasswordUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

/**
 * 用户业务实现类
 *
 * @Service 标记这是一个业务逻辑类，Spring 会自动创建它的实例并管理
 *
 * 类比：
 *   Controller = 前台接待员（接收请求，返回结果）
 *   Service    = 后台办事员（处理具体的业务逻辑）
 *   Mapper     = 档案室管理员（负责和数据库打交道）
 *
 *   请求流程：Controller → Service → Mapper → 数据库
 */
@Service
public class UserServiceImpl implements UserService {

    /**
     * @Autowired 自动注入
     * Spring 会自动找到 UserMapper 的实例并赋值给这个变量
     * 你不需要手动 new UserMapper()
     */
    @Autowired
    private UserMapper userMapper;

    @Autowired
    private JwtUtils jwtUtils;

    /**
     * 用户注册
     *
     * 业务流程：
     * 1. 参数校验（用户名不为空、密码不为空、两次密码一致）
     * 2. 检查用户名是否已存在
     * 3. 密码加密
     * 4. 存入数据库
     */
    @Override
    public User register(RegisterDTO registerDTO) {

        // ========== 1. 参数校验 ==========
        // StrUtil.isBlank() 判断字符串是否为空或纯空格，来自 Hutool 工具库
        if (StrUtil.isBlank(registerDTO.getUsername())) {
            throw new RuntimeException("用户名不能为空");
        }
        if (StrUtil.isBlank(registerDTO.getPassword())) {
            throw new RuntimeException("密码不能为空");
        }
        if (!registerDTO.getPassword().equals(registerDTO.getConfirmPassword())) {
            throw new RuntimeException("两次输入的密码不一致");
        }
        if (registerDTO.getUsername().length() < 3 || registerDTO.getUsername().length() > 20) {
            throw new RuntimeException("用户名长度需在3-20个字符之间");
        }
        if (registerDTO.getPassword().length() < 6) {
            throw new RuntimeException("密码长度不能少于6位");
        }

        // ========== 2. 检查用户名是否已存在 ==========
        // QueryWrapper 是 MyBatis-Plus 提供的条件构建器
        // 下面这行等价于 SQL：SELECT * FROM user WHERE username = 'xxx'
        QueryWrapper<User> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("username", registerDTO.getUsername());
        User existUser = userMapper.selectOne(queryWrapper);

        if (existUser != null) {
            throw new RuntimeException("用户名已存在");
        }

        // ========== 3. 创建用户对象并加密密码 ==========
        User user = new User();
        user.setUsername(registerDTO.getUsername());
        user.setPassword(PasswordUtils.encode(registerDTO.getPassword()));  // BCrypt 加密
        user.setNickname(
                StrUtil.isBlank(registerDTO.getNickname())
                        ? registerDTO.getUsername()    // 如果没填昵称，默认用用户名
                        : registerDTO.getNickname()
        );
        user.setStatus(1);  // 正常状态

        // ========== 4. 存入数据库 ==========
        // insert() 方法由 BaseMapper 提供，执行 INSERT INTO user (...) VALUES (...)
        // 插入成功后，MyBatis-Plus 会自动把数据库生成的自增ID回填到 user.id 中
        userMapper.insert(user);

        // 返回前把密码清空，不要暴露给前端
        user.setPassword(null);
        return user;
    }

    /**
     * 用户登录
     *
     * 业务流程：
     * 1. 参数校验
     * 2. 根据用户名查询用户
     * 3. 验证密码
     * 4. 生成 JWT Token
     * 5. 返回 Token 和用户信息
     */
    @Override
    public Map<String, Object> login(LoginDTO loginDTO) {

        // ========== 1. 参数校验 ==========
        if (StrUtil.isBlank(loginDTO.getUsername())) {
            throw new RuntimeException("用户名不能为空");
        }
        if (StrUtil.isBlank(loginDTO.getPassword())) {
            throw new RuntimeException("密码不能为空");
        }

        // ========== 2. 查询用户 ==========
        QueryWrapper<User> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("username", loginDTO.getUsername());
        User user = userMapper.selectOne(queryWrapper);

        if (user == null) {
            throw new RuntimeException("用户名或密码错误");
            // 安全原则：不要告诉用户"用户名不存在"，防止被人探测有效用户名
        }

        // ========== 3. 验证密码 ==========
        if (!PasswordUtils.matches(loginDTO.getPassword(), user.getPassword())) {
            throw new RuntimeException("用户名或密码错误");
        }

        // ========== 4. 检查账号状态 ==========
        if (user.getStatus() == 0) {
            throw new RuntimeException("账号已被禁用，请联系管理员");
        }

        // ========== 5. 生成 Token ==========
        String token = jwtUtils.generateToken(user.getId(), user.getUsername(), "USER");

        // ========== 6. 组装返回数据 ==========
        Map<String, Object> result = new HashMap<>();
        result.put("token", token);

        // 返回的用户信息不包含密码
        user.setPassword(null);
        result.put("user", user);

        return result;
    }

    /**
     * 根据ID获取用户信息
     */
    @Override
    public User getUserById(Long userId) {
        User user = userMapper.selectById(userId);
        if (user != null) {
            user.setPassword(null);  // 不暴露密码
        }
        return user;
    }
}