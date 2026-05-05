package com.souten.springbootbase.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.souten.springbootbase.common.CustomException;
import com.souten.springbootbase.common.enums.ResultCodeEnum;
import com.souten.springbootbase.entity.UserAddress;
import com.souten.springbootbase.mapper.UserAddressMapper;
import com.souten.springbootbase.service.UserAddressService;
import com.souten.springbootbase.vo.request.AddressCreateVO;
import com.souten.springbootbase.vo.response.AddressVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import jakarta.annotation.Resource;
import java.util.ArrayList;
import java.util.List;

@Service
public class UserAddressServiceImpl implements UserAddressService {

    private static final Logger log = LoggerFactory.getLogger(UserAddressServiceImpl.class);

    @Resource
    private UserAddressMapper userAddressMapper;

    @Override
    public List<AddressVO> getAddressList(Long userId) {
        LambdaQueryWrapper<UserAddress> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(UserAddress::getUserId, userId);
        wrapper.orderByDesc(UserAddress::getIsDefault);
        wrapper.orderByDesc(UserAddress::getCreateTime);
        List<UserAddress> addressList = userAddressMapper.selectList(wrapper);

        List<AddressVO> voList = new ArrayList<>();
        for (UserAddress address : addressList) {
            AddressVO vo = new AddressVO();
            BeanUtils.copyProperties(address, vo);
            voList.add(vo);
        }
        return voList;
    }

    @Override
    public AddressVO getAddressById(Long id) {
        UserAddress address = userAddressMapper.selectById(id);
        if (address == null) {
            return null;
        }
        AddressVO vo = new AddressVO();
        BeanUtils.copyProperties(address, vo);
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void addAddress(Long userId, AddressCreateVO vo) {
        UserAddress address = new UserAddress();
        BeanUtils.copyProperties(vo, address);
        address.setUserId(userId);

        // 如果设为默认，先取消其他默认地址
        if (vo.getIsDefault() != null && vo.getIsDefault() == 1) {
            clearDefaultAddress(userId);
        }

        userAddressMapper.insert(address);
        log.info("新增地址: userId={}, addressId={}", userId, address.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateAddress(Long id, AddressCreateVO vo) {
        UserAddress address = userAddressMapper.selectById(id);
        if (address == null) {
            throw new CustomException(ResultCodeEnum.DATA_NOT_EXIST);
        }
        BeanUtils.copyProperties(vo, address);
        address.setId(id);

        // 如果设为默认，先取消其他默认地址
        if (vo.getIsDefault() != null && vo.getIsDefault() == 1) {
            clearDefaultAddress(address.getUserId());
        }

        userAddressMapper.updateById(address);
        log.info("更新地址: addressId={}", id);
    }

    @Override
    public void deleteAddress(Long id) {
        UserAddress address = userAddressMapper.selectById(id);
        if (address == null) {
            throw new CustomException(ResultCodeEnum.DATA_NOT_EXIST);
        }
        userAddressMapper.deleteById(id);
        log.info("删除地址: addressId={}", id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void setDefaultAddress(Long userId, Long id) {
        clearDefaultAddress(userId);
        UserAddress address = userAddressMapper.selectById(id);
        if (address == null) {
            throw new CustomException(ResultCodeEnum.DATA_NOT_EXIST);
        }
        address.setIsDefault(1);
        userAddressMapper.updateById(address);
        log.info("设置默认地址: userId={}, addressId={}", userId, id);
    }

    private void clearDefaultAddress(Long userId) {
        LambdaQueryWrapper<UserAddress> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(UserAddress::getUserId, userId);
        wrapper.eq(UserAddress::getIsDefault, 1);
        UserAddress defaultAddr = userAddressMapper.selectOne(wrapper);
        if (defaultAddr != null) {
            defaultAddr.setIsDefault(0);
            userAddressMapper.updateById(defaultAddr);
        }
    }
}
