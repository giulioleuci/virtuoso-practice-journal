/** `react-native-svg` for the tests: the SVG elements themselves. */
import { createElement } from "react";

const tag = (name: string) => (props: any) => createElement(name, props);
export default tag("svg");
export const Svg = tag("svg"), Path = tag("path"), Circle = tag("circle"), Line = tag("line"), Rect = tag("rect"), G = tag("g"), Text = tag("text"), Polygon = tag("polygon"), Polyline = tag("polyline"), Ellipse = tag("ellipse");
