package com.souten.springbootbase.service;

import com.souten.springbootbase.vo.request.AddressCreateVO;
import com.souten.springbootbase.vo.response.AddressVO;

import java.util.List;

public interface UserAddressService {

    List<AddressVO> getAddressList(Long userId);

    AddressVO getAddressById(Long id);

    void addAddress(Long userId, AddressCreateVO vo);

    void updateAddress(Long id, Long userId, AddressCreateVO vo);

    void deleteAddress(Long id, Long userId);

    void setDefaultAddress(Long userId, Long id);
}
