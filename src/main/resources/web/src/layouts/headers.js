import React from 'react'
import 'antd/dist/antd.css'
import { Layout, Icon, Menu, Dropdown, message } from 'antd'
import getQueryString from '@/utils/getCookies'
import '../pages/landing/less/index.less'
import request from '@/utils/axios'
const { Header } = Layout
const getCookies = getQueryString.getCookie

class Headers extends React.Component {
  componentDidMount() {
    // if (!getCookies('username')) {
    //   window.location.href = `/banshan/login?jumpto=${window.location.href}`
    // }
  }
  // 登出
  handleDropdownClick = () => {
    request(`/user/quit`, {
      method: 'POST',
    }).then(res => {
      if (res && res.code === 200) {
        // window.location.href = `/banshan/login?jumpto=${window.location.href}`
        window.location.href =
          // 'https://test-cas.baijia.com/cas/logout?service=http%3A%2F%2Flocalhost:8094%2Fbanshan%2Fcase%2FcaseList%2F1'
          'https://cas.baijia.com/cas/logout?service=http%3A%2F%2Fqa.baijia.com%2Fbanshan%2Fcase%2FcaseList%2F1'
      } else {
        message.error(res.msg)
      }
    })
  }

  render() {
    const menu = (
      <Menu className="menu" onClick={this.handleDropdownClick}>
        <Menu.Item key="logout">
          <span>
            <Icon type="logout" />
            退出登录
          </span>
        </Menu.Item>
      </Menu>
    )
    return getCookies('username') ? (
      <Header style={{ zIndex: 9 }}>
        <a href="/banshan/" style={{ color: '#fff', fontSize: 24 }}>
          AgileTC
        </a>
        {getCookies('username') ? (
          <Dropdown overlay={menu} overlayClassName="dropStyle" placement="bottomLeft">
            <div className="user">
              <Icon type="user" className="userIcon" />
              <span className="username">{getCookies('username')}</span>
              <Icon type="down" className="dowm" />
            </div>
          </Dropdown>
        ) : (
          <a href="/banshan/login" className="loginCss">
            登录/注册
          </a>
        )}
      </Header>
    ) : null
  }
}
export default Headers
