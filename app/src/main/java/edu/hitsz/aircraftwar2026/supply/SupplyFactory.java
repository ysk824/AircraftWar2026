package edu.hitsz.aircraftwar2026.supply;

/**
 * 道具工厂（简单工厂模式）：根据类型字符串创建道具实例。
 */
public class SupplyFactory {

    private SupplyFactory() {
    }

    /**
     * 创建道具实例。
     *
     * @param type      道具类型：blood / fire / firePlus / bomb / freeze
     * @param locationX x 坐标
     * @param locationY y 坐标
     * @param speedX    x 方向速度
     * @param speedY    y 方向速度
     * @return 道具实例，类型非法时返回 null
     */
    public static AbstractSupply createSupply(String type, int locationX, int locationY,
                                              int speedX, int speedY) {
        switch (type) {
            case "blood":
                return new BloodSupply(locationX, locationY, speedX, speedY);
            case "fire":
                return new FireSupply(locationX, locationY, speedX, speedY);
            case "firePlus":
                return new FirePlusSupply(locationX, locationY, speedX, speedY);
            case "bomb":
                return new BombSupply(locationX, locationY, speedX, speedY);
            case "freeze":
                return new FreezeSupply(locationX, locationY, speedX, speedY);
            default:
                return null;
        }
    }
}
