package io.github.natswarchuan.module.security.helper;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.RoleConstant;
import io.github.natswarchuan.exception.AccessDeniedBusinessException;
import io.github.natswarchuan.exception.UnauthorizedBusinessException;
import io.github.natswarchuan.core.annotation.EntitySecurity;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

@EntitySecurity(permitAll = true)
public class PublicEntity {}
