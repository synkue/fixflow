package com.fixflow.service;

import com.fixflow.dto.ChangePasswordDTO;
import com.fixflow.dto.LoginDTO;
import com.fixflow.vo.LoginVO;
import com.fixflow.vo.UserInfoVO;

public interface AuthService {
    LoginVO login(LoginDTO dto, String ip, String userAgent);

    void logout(String token);

    UserInfoVO currentUserInfo();

    void changePassword(ChangePasswordDTO dto);
}
