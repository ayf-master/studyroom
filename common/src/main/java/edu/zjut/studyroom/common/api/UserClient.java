package edu.zjut.studyroom.common.api;

import edu.zjut.studyroom.common.dto.UserDTO;
import edu.zjut.studyroom.common.result.Result;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@FeignClient(name = "user-service", path = "/internal/user")
public interface UserClient {

    @GetMapping("/{id}")
    Result<UserDTO> getUser(@PathVariable("id") Long id);

    @PostMapping("/batch")
    Result<List<UserDTO>> batchGet(@RequestBody List<Long> ids);
}