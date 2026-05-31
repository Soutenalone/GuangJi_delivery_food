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
        wrapper.eq(UserAddress::getUserId, userId.longValue());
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
        UserAddress address = userAddressMapper.selectById(id.longValue());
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
        try {
            UserAddress address = new UserAddress();
            address.setUserId(userId.longValue());
            address.setName(vo.getName());
            address.setPhone(vo.getPhone());
            address.setProvince(vo.getProvince());
            address.setCity(vo.getCity());
            address.setDistrict(vo.getDistrict());
            address.setDetail(vo.getDetail());
            address.setIsDefault(vo.getIsDefault() != null ? vo.getIsDefault() : 0);
            address.setCreateTime(java.time.LocalDateTime.now());
            address.setUpdateTime(java.time.LocalDateTime.now());

            if (vo.getIsDefault() != null && vo.getIsDefault() == 1) {
                clearDefaultAddress(userId.longValue());
            }

            userAddressMapper.insert(address);
            log.info("新增地址: userId={}, addressId={}", userId, address.getId());
        } catch (Exception e) {
            log.error("新增地址失败: userId={}, vo={}", userId, vo, e);
            throw e;
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateAddress(Long id, Long userId, AddressCreateVO vo) {
        UserAddress address = userAddressMapper.selectById(id.longValue());
        if (address == null) {
            throw new CustomException(ResultCodeEnum.DATA_NOT_EXIST);
        }
        if (!address.getUserId().equals(userId.longValue())) {
            throw new CustomException(ResultCodeEnum.NO_PERMISSION);
        }
        if (vo.getName() != null) address.setName(vo.getName());
        if (vo.getPhone() != null) address.setPhone(vo.getPhone());
        if (vo.getProvince() != null) address.setProvince(vo.getProvince());
        if (vo.getCity() != null) address.setCity(vo.getCity());
        if (vo.getDistrict() != null) address.setDistrict(vo.getDistrict());
        if (vo.getDetail() != null) address.setDetail(vo.getDetail());
        if (vo.getIsDefault() != null) {
            address.setIsDefault(vo.getIsDefault());
            if (vo.getIsDefault() == 1) {
                clearDefaultAddress(address.getUserId());
            }
        }
        address.setUpdateTime(java.time.LocalDateTime.now());
        userAddressMapper.updateById(address);
        log.info("更新地址: addressId={}, userId={}", id, userId);
    }

    @Override
    public void deleteAddress(Long id, Long userId) {
        UserAddress address = userAddressMapper.selectById(id.longValue());
        if (address == null) {
            throw new CustomException(ResultCodeEnum.DATA_NOT_EXIST);
        }
        if (!address.getUserId().equals(userId.longValue())) {
            throw new CustomException(ResultCodeEnum.NO_PERMISSION);
        }
        userAddressMapper.deleteById(id.longValue());
        log.info("删除地址: addressId={}, userId={}", id, userId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void setDefaultAddress(Long userId, Long id) {
        clearDefaultAddress(userId.longValue());
        UserAddress address = userAddressMapper.selectById(id.longValue());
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
